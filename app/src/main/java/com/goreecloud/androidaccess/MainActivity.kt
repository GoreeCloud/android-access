package com.goreecloud.androidaccess

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val lab = PolicyLab { SystemClock.elapsedRealtime() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AccessApp(lab) }
    }
    override fun onStop() {
        lab.stop()
        super.onStop()
    }
}

private val Jade = Color(0xFFA7DEC6)
private val Graphite = Color(0xFF101518)
private val Slate = Color(0xFF20292E)
private val Dark = darkColorScheme(primary = Jade, onPrimary = Color(0xFF14382C), background = Graphite,
    surface = Slate, onSurface = Color(0xFFE6EFF0), surfaceVariant = Color(0xFF344147), onSurfaceVariant = Color(0xFFC4D0D3))
private val Light = lightColorScheme(primary = Color(0xFF24634F), surface = Color(0xFFF0F5F3), background = Color(0xFFF8FBFA))
private enum class Page(val title: String, val glyph: String) {
    HOME("Home", "⌂"), APPS("Apps", "▦"), ACTIVITY("Activity", "≋"), TOOLS("Tools", "◇"), SETTINGS("Settings", "⚙")
}

@Composable private fun AccessApp(lab: PolicyLab) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var dark by rememberSaveable { mutableStateOf(true) }
    var state by remember { mutableStateOf(lab.snapshot()) }
    var duration by remember(state.review?.id) { mutableStateOf(Duration.ONCE) }
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(false) }
    fun refresh() { state = lab.snapshot() }
    LaunchedEffect(lab) { while (true) { refresh(); delay(500) } }
    MaterialTheme(colorScheme = if (dark) Dark else Light) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
            Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding()) {
                NavigationBar(containerColor = Color.Transparent, windowInsets = WindowInsets(0,0,0,0)) {
                    Page.entries.forEach { p ->
                        NavigationBarItem(selected = page == p, onClick = { page = p },
                            icon = { Text(p.glyph, style = MaterialTheme.typography.titleLarge) },
                            label = { Text(p.title) })
                    }
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Spacer(Modifier.height(10.dp))
                Text("Android Access", style = MaterialTheme.typography.headlineMedium)
                Text("LOCAL POLICY LAB · ALPHA.2", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("Simulation only. No ADB, root, Android permissions, real client access or system changes.",
                        Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
                when (page) {
                    Page.HOME -> {
                        Panel {
                            Text(if (state.mode == LabMode.ACTIVE) "Simulation active" else if (state.mode == LabMode.LOCKED) "Lockdown enabled" else "Ready to explore",
                                style = MaterialTheme.typography.headlineSmall)
                            Text("Access Guard · " + state.mode.name.lowercase())
                            Text("${state.grants.size} active demo grants · ${state.events.size} recorded events")
                            when (state.mode) {
                                LabMode.STOPPED -> Button({ lab.start(); refresh() }, Modifier.fillMaxWidth()) { Text("Start simulation") }
                                LabMode.ACTIVE -> OutlinedButton({ lab.stop(); refresh() }, Modifier.fillMaxWidth()) { Text("Stop and revoke all") }
                                LabMode.LOCKED -> OutlinedButton({ lab.reset(); refresh() }, Modifier.fillMaxWidth()) { Text("Clear lockdown") }
                            }
                        }
                        Button({ lab.lockdown(); refresh() }, Modifier.fillMaxWidth(), enabled = state.mode != LabMode.LOCKED) { Text("Lockdown") }
                        OutlinedButton({ page = Page.APPS }, Modifier.fillMaxWidth()) { Text("Explore demo authorizations") }
                        Text("Recent activity", style = MaterialTheme.typography.titleLarge)
                        if (state.events.isEmpty()) Text("No events yet. Start a simulation to explore.")
                        state.events.take(3).forEach { Text(it.message) }
                    }
                    Page.APPS -> {
                        Text("Fictional clients", style = MaterialTheme.typography.titleLarge)
                        if (state.mode != LabMode.ACTIVE) Text("Start the simulation on Home to approve a demo capability.")
                        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Find fictional clients") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val clients = DemoClient.entries.filter { it.label.contains(search, ignoreCase = true) }
                        if (clients.isEmpty()) Text("No matching fictional clients.")
                        clients.forEach { client ->
                            Panel {
                                Text(client.label, style = MaterialTheme.typography.titleMedium)
                                Capability.entries.forEach { cap ->
                                    val grant = state.grants.find { it.client == client && it.capability == cap }
                                    Text(cap.title)
                                    Text(if (grant == null) "Not authorized" else if (grant.once) "One operation" else "Temporary demo grant")
                                    if (grant != null) {
                                        val remaining = ((grant.expiresAt - state.now).coerceAtLeast(0) + 999) / 1000
                                        Text("Expires in " + (remaining / 60) + "m " + (remaining % 60) + "s", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (grant == null) OutlinedButton({ lab.beginReview(client, cap); refresh() },
                                            enabled = state.mode == LabMode.ACTIVE) { Text("Review") }
                                        else OutlinedButton({ lab.revoke(client, cap); refresh() }) { Text("Revoke") }
                                        TextButton({ lab.request(client, cap); refresh() }, enabled = state.mode == LabMode.ACTIVE) { Text("Test read") }
                                    }
                                }
                            }
                        }
                    }
                    Page.ACTIVITY -> {
                        Text("Access Timeline", style = MaterialTheme.typography.titleLarge)
                        Text("Up to 50 in-memory fictional events. No device or app data is collected.")
                        FilterChip(selected = filter, onClick = { filter = !filter }, label = { Text("Denials and lockdown only") })
                        val visible = state.events.filter { !filter || it.message.contains("Denied") || it.message.contains("Lockdown") || it.message.contains("anomaly") }
                        if (visible.isEmpty()) Text("No matching demo events.")
                        visible.forEach { event -> Panel { Text("#${event.sequence}", color = MaterialTheme.colorScheme.primary); Text(event.message) } }
                    }
                    Page.TOOLS -> {
                        Text("Access Doctor", style = MaterialTheme.typography.titleLarge)
                        Panel {
                            Text("Environment")
                            Text("Android API ${android.os.Build.VERSION.SDK_INT}")
                            Text("Backend: in-memory simulation")
                            Text("Network: not requested")
                            Text("System privilege: not requested")
                            Text("Real activation: not implemented")
                            OutlinedButton({ refresh() }) { Text("Refresh diagnostics") }
                        }
                    }
                    Page.SETTINGS -> {
                        Text("Preferences", style = MaterialTheme.typography.titleLarge)
                        Panel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Dark appearance", Modifier.weight(1f))
                                Switch(checked = dark, onCheckedChange = { dark = it })
                            }
                            Text("Demo grants and pending reviews are revoked when the activity stops. All security state is in memory.")
                            Text("No accounts, telemetry, cloud sync or privileged access.")
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        state.review?.let { review ->
            AlertDialog(onDismissRequest = { lab.cancelReview(review.id); refresh() }, title = { Text("Review demo request") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(review.client.label)
                    Text(review.capability.title)
                    Text("This authorizes only a fictional read inside the local simulation.")
                    Text("Review expires in " + (((review.expiresAt - state.now).coerceAtLeast(0) + 999) / 1000) + " seconds")
                    Duration.entries.forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = duration == option, onClick = { duration = option })
                            Text(option.title)
                        }
                    }
                } }, confirmButton = { TextButton({
                    lab.approve(review.id, duration); refresh()
                }, enabled = state.mode == LabMode.ACTIVE) { Text("Approve demo") } },
                dismissButton = { TextButton({ lab.denyReview(review.id); refresh() }) { Text("Deny") } })
        }
    }
}

@Composable private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
