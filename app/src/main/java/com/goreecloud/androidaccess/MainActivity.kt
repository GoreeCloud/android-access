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
    var page by remember { mutableStateOf(Page.HOME) }
    var dark by remember { mutableStateOf(true) }
    var state by remember { mutableStateOf(lab.snapshot()) }
    var pending by remember { mutableStateOf<Pair<DemoClient, Capability>?>(null) }
    var duration by remember { mutableStateOf(Duration.ONCE) }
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
                Text("LOCAL POLICY LAB · ALPHA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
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
                        DemoClient.entries.forEach { client ->
                            Panel {
                                Text(client.label, style = MaterialTheme.typography.titleMedium)
                                Capability.entries.forEach { cap ->
                                    val grant = state.grants.find { it.client == client && it.capability == cap }
                                    Text(cap.title)
                                    Text(if (grant == null) "Not authorized" else if (grant.once) "One operation" else "Temporary demo grant")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (grant == null) OutlinedButton({ duration = Duration.ONCE; pending = client to cap },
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
                        if (state.events.isEmpty()) Text("No demo events recorded.")
                        state.events.forEach { event -> Panel { Text("#${event.sequence}", color = MaterialTheme.colorScheme.primary); Text(event.message) } }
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
                            Text("Demo grants are revoked when the activity stops. All state is in memory.")
                            Text("No accounts, telemetry, cloud sync or privileged access.")
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        pending?.let { pair ->
            AlertDialog(onDismissRequest = { pending = null }, title = { Text("Review demo request") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pair.first.label)
                    Text(pair.second.title)
                    Text("This authorizes only a fictional read inside the local simulation.")
                    Duration.entries.forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = duration == option, onClick = { duration = option })
                            Text(option.title)
                        }
                    }
                } }, confirmButton = { TextButton({
                    lab.grant(pair.first, pair.second, duration); pending = null; refresh()
                }, enabled = state.mode == LabMode.ACTIVE) { Text("Approve demo") } },
                dismissButton = { TextButton({ lab.deny(pair.first, pair.second); pending = null; refresh() }) { Text("Deny") } })
        }
    }
}

@Composable private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
