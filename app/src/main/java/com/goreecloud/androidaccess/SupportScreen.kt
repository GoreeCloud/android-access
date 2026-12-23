package com.goreecloud.androidaccess

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private const val REPOSITORY = "https://github.com/GoreeCloud/android-access"
private const val PRIVATE_REPORT = "$REPOSITORY/security/advisories/new"

// Request reduced suggestions; this is not a guarantee against IME learning.
private val ReportKeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)

@Composable internal fun SupportScreen(onClose: () -> Unit, readBuild: () -> SelfDiagnostics) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf(SupportDraft()) }
    var preview by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    fun discardDraft() {
        confirmDiscard = false
        preview = null
        editing = false
        draft = SupportDraft()
        status = null
    }
    fun back() {
        when {
            confirmDiscard -> confirmDiscard = false
            preview != null -> { preview = null; status = null }
            editing && draft.hasInput -> confirmDiscard = true
            editing -> discardDraft()
            else -> onClose()
        }
    }
    fun open(url: String) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
        catch (_: ActivityNotFoundException) { status = "No browser is available. Nothing was sent." }
        catch (_: SecurityException) { status = "Unable to open the link. Nothing was sent." }
    }
    val scroll = rememberScrollState()
    LaunchedEffect(editing, preview != null) { scroll.scrollTo(0) }
    BackHandler { back() }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard unfinished report?") },
            text = { Text("Your report is not saved. Discarding removes your current draft.") },
            confirmButton = { TextButton({ discardDraft() }) { Text("Discard report") } },
            dismissButton = { TextButton({ confirmDiscard = false }) { Text("Keep editing") } }
        )
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 24.dp)
            .verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.height(8.dp))
            TextButton({ back() }) { Text("Back") }
            Text("Support", style = MaterialTheme.typography.headlineMedium)
            when {
                preview != null -> {
                    Text("Review report", style = MaterialTheme.typography.titleLarge)
                    Text("Check the text for private information before sharing. Nothing has been sent.")
                    Text(preview.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Button({
                        val body = preview ?: return@Button
                        try {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            context.startActivity(Intent.createChooser(intent, "Choose a trusted destination"))
                            status = "Share chooser opened. Delivery is not confirmed."
                        } catch (_: ActivityNotFoundException) {
                            status = "No sharing app is available. Nothing was sent."
                        } catch (_: SecurityException) {
                            status = "Sharing was blocked. Nothing was sent."
                        }
                    }, Modifier.fillMaxWidth()) { Text("Share reviewed report") }
                    OutlinedButton({ preview = null; status = null }, Modifier.fillMaxWidth()) { Text("Edit report") }
                }
                editing -> {
                    Text("Report a bug", style = MaterialTheme.typography.titleLarge)
                    Text("Draft stays in app memory and is discarded when the app pauses, including when you switch apps. Leaving an edited draft asks for confirmation. Auto-correction is requested off for report fields. On Android 13 and later, the app requests that Recents omit screenshots. Your keyboard and device may handle typed text independently; screenshots and sharing are still possible. Do not enter passwords, tokens, personal information or exploit details.")
                    OutlinedTextField(value = draft.summary, onValueChange = { draft = draft.copy(summary = it.take(120)) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Summary") }, singleLine = true, keyboardOptions = ReportKeyboardOptions)
                    OutlinedTextField(value = draft.steps, onValueChange = { draft = draft.copy(steps = it.take(1600)) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Steps to reproduce") }, minLines = 2, keyboardOptions = ReportKeyboardOptions)
                    OutlinedTextField(value = draft.expected, onValueChange = { draft = draft.copy(expected = it.take(800)) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Expected behavior (optional)") }, minLines = 2, keyboardOptions = ReportKeyboardOptions)
                    OutlinedTextField(value = draft.actual, onValueChange = { draft = draft.copy(actual = it.take(1600)) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Actual behavior") }, minLines = 2, keyboardOptions = ReportKeyboardOptions)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = draft.includeBuild, role = Role.Checkbox,
                            onValueChange = { draft = draft.copy(includeBuild = it) }),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = draft.includeBuild, onCheckedChange = null)
                        Text("Include optional own-app build details", Modifier.padding(start = 12.dp))
                    }
                    Button({
                        val build = if (draft.includeBuild) readBuild() as? SelfDiagnostics.Available else null
                        preview = draft.render(build)
                        if (draft.includeBuild && build == null) status = "Build details unavailable; report contains your text only."
                    }, enabled = draft.valid, modifier = Modifier.fillMaxWidth()) { Text("Preview report") }
                    Text("Summary, reproduction steps and actual behavior are required.", style = MaterialTheme.typography.bodySmall)
                }
                else -> {
                    Text("Help and troubleshooting", style = MaterialTheme.typography.titleLarge)
                    Text("Confirm recovery before starting the simulation. A paused app revokes demo grants. Access Doctor inspects only this app.")
                    Button({ draft = SupportDraft(); status = null; editing = true }, Modifier.fillMaxWidth()) { Text("Report a bug") }
                    Text("Prepare and review a report locally, then share it with a destination you choose. The app does not submit reports automatically.")
                    OutlinedButton({ open(REPOSITORY) }, Modifier.fillMaxWidth()) { Text("Official repository and documentation") }
                    OutlinedButton({ open(PRIVATE_REPORT) }, Modifier.fillMaxWidth()) { Text("Report a vulnerability privately") }
                    Text("Vulnerabilities: use GitHub's private reporting form. Do not post sensitive security details in public issues.")
                    Text("Build information: use Access Doctor on Tools.", style = MaterialTheme.typography.bodySmall)
                }
            }
            status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.height(12.dp))
        }
    }
}
