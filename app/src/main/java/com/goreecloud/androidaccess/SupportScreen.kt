package com.goreecloud.androidaccess

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Filled
import com.goreecloud.androidaccess.helper.Heading
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.Outlined
import com.goreecloud.androidaccess.helper.Wizard

private const val REPOSITORY = "https://github.com/GoreeCloud/android-access"
private const val PRIVATE_REPORT = "$REPOSITORY/security/advisories/new"

// Request reduced suggestions; this is not a guarantee against IME learning.
private val ReportKeyboardOptions = KeyboardOptions(autoCorrectEnabled = false)

@Composable internal fun SupportScreen(colors: HelperColors, onClose: () -> Unit, readBuild: () -> SelfDiagnostics) {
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
    BackHandler { back() }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Throw this report away?") },
            text = { Text("It isn't saved anywhere else.") },
            confirmButton = { TextButton({ discardDraft() }) { Text("Throw away") } },
            dismissButton = { TextButton({ confirmDiscard = false }) { Text("Keep") } }
        )
    }

    key(editing, preview != null) {
        Wizard(colors, {
            when {
                preview != null -> {
                    Outlined(colors, "Edit") { preview = null; status = null }
                    Filled(colors, "Share") {
                        status = try {
                            val report = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, preview)
                            context.startActivity(Intent.createChooser(report, "Choose who gets it"))
                            "You choose who gets it. This app can't see if it arrived."
                        } catch (_: ActivityNotFoundException) {
                            "No app here can share it. Nothing was sent."
                        } catch (_: SecurityException) {
                            "Android blocked sharing. Nothing was sent."
                        }
                    }
                }
                editing && draft.valid -> Filled(colors, "Read it over") {
                    val build = if (draft.includeBuild) readBuild() as? SelfDiagnostics.Available else null
                    preview = draft.render(build)
                    status = if (draft.includeBuild && build == null) "The app and Android version could not be added." else null
                }
                editing -> Outlined(colors, "Read it over", enabled = false) {}
            }
        }) {
            IconButton({ back() }, Modifier.offset(x = (-12).dp).size(48.dp).semantics { contentDescription = "Back" }) { Sign(Signs.BACK, colors.text, 28.dp, 2.4f) }
            when {
                preview != null -> {
                    Heading("Read it over", Modifier.padding(top = 4.dp))
                    Words("Is there anything private in it? Nothing has been sent.", colors, Modifier.padding(top = 6.dp, bottom = 20.dp))
                    Text(preview.orEmpty(), color = colors.text, fontSize = 16.sp, lineHeight = 24.sp)
                }
                editing -> {
                    Heading("Report a bug", Modifier.padding(top = 4.dp))
                    Words("No passwords or private details, please. It's gone when you leave the app.", colors, Modifier.padding(top = 6.dp))
                    ReportField(colors, "In a few words", "The code never appears", draft.summary, 1) { draft = draft.copy(summary = it.take(120)) }
                    ReportField(colors, "What did you do?", "Step by step", draft.steps, 2) { draft = draft.copy(steps = it.take(1600)) }
                    ReportField(colors, "What happened?", "What you saw", draft.actual, 2) { draft = draft.copy(actual = it.take(1600)) }
                    ReportField(colors, "What did you expect?", "You can skip this", draft.expected, 1) { draft = draft.copy(expected = it.take(800)) }
                    Spacer(Modifier.height(14.dp))
                    SwitchLine(colors, "Add app and Android version", draft.includeBuild) { draft = draft.copy(includeBuild = it) }
                }
                else -> {
                    Heading("Support", Modifier.padding(top = 4.dp))
                    Art(150, Modifier.padding(top = 20.dp, bottom = 20.dp)) {
                        line("M-34 64h196", colors.cable, 10f)
                        block(colors.cable, 156f, 42f, 40f, 44f, 10f); block(colors.cable, 190f, 53f, 28f, 22f, 3f)
                        filled("M230 10h92a20 20 0 0 1 20 20v64a20 20 0 0 1-20 20h-46l-30 24v-24h-16a20 20 0 0 1-20-20V30a20 20 0 0 1 20-20z", colors.mint)
                        line("M276 34v30M276 88v.1", colors.onMint, 11f)
                    }
                    Fact(colors, "Report a bug", detail = "You choose who gets it", height = 80.dp, onClick = { draft = SupportDraft(); status = null; editing = true },
                        after = { Sign(Signs.NEXT, colors.soft, 20.dp) }) { Sign(Signs.BUG, colors.mint) }
                    Fact(colors, "Report a security problem", detail = "Privately, on GitHub", height = 80.dp, onClick = { open(PRIVATE_REPORT) },
                        after = { Sign(Signs.OUT, colors.soft, 20.dp) }) { Sign(Signs.SHIELD, colors.mint) }
                    Fact(colors, "Source and guides", detail = "Opens GitHub", height = 80.dp, onClick = { open(REPOSITORY) },
                        after = { Sign(Signs.OUT, colors.soft, 20.dp) }) { Sign(Signs.SOURCE, colors.mint) }
                    Words("This app never sends anything by itself.", colors, Modifier.padding(top = 18.dp))
                }
            }
            status?.let { Text(it, Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.cableText, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

/** One line to write on, with its question above it. The question is part of the field, so a tap on it starts writing. */
@Composable private fun ReportField(colors: HelperColors, question: String, example: String, value: String, lines: Int, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, Modifier.fillMaxWidth().padding(top = 22.dp).semantics { contentDescription = question },
        textStyle = TextStyle(color = colors.text, fontSize = 18.sp, lineHeight = 26.sp), singleLine = lines == 1, minLines = lines,
        cursorBrush = SolidColor(colors.mint), keyboardOptions = ReportKeyboardOptions) { field ->
        Column(Modifier.fillMaxWidth().drawBehind { underline(colors) }.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(question, color = colors.mint, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
            Box {
                if (value.isEmpty()) Text(example, color = colors.soft, fontSize = 18.sp, lineHeight = 26.sp)
                field()
            }
        }
    }
}
