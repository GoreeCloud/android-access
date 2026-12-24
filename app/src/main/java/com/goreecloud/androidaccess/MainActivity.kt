package com.goreecloud.androidaccess

import android.os.Bundle
import android.content.Context
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import android.os.SystemClock
import android.view.WindowManager
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.goreecloud.ui.material3.GoreeDestination
import com.goreecloud.ui.material3.GoreeFloatingNavigationBar
import com.goreecloud.ui.material3.GoreeCloudExpressiveTheme
import com.goreecloud.ui.material3.GoreeAccent
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.HelperFlow
import com.goreecloud.androidaccess.helper.HelperSetup
import com.goreecloud.androidaccess.helper.RunningContent
import com.goreecloud.androidaccess.helper.StopEverything
import com.goreecloud.androidaccess.helper.coversApp
import com.goreecloud.androidaccess.helper.rememberHelperView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class LabViewModel : ViewModel() {
    val lab = PolicyLab { SystemClock.elapsedRealtime() }
    /** Kept here so that rotating the phone does not count as leaving the app. */
    internal var screenPrivacy by mutableStateOf<ScreenPrivacy?>(null)
}
class MainActivity : ComponentActivity() {
    private val model by lazy { ViewModelProvider(this)[LabViewModel::class.java] }
    private var resumed by mutableStateOf(false)
    private var foregroundEpoch by mutableLongStateOf(0L)
    private val inspection by lazy { InspectionConnection(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Recents previews can retain report text even after in-memory state is discarded.
        // Hidden first; the person's own choice is applied next, before anything is shown.
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        applyScreenPrivacy(model.screenPrivacy ?: ScreenPrivacy.restore(preferences().all))
        enableEdgeToEdge()
        setContent {
            AccessApp(model.lab, resumed, inspection, foregroundEpoch, ::matchSystemBars,
                model.screenPrivacy ?: ScreenPrivacy(), ::changeScreenPrivacy)
        }
    }
    private fun preferences() = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private fun applyScreenPrivacy(choice: ScreenPrivacy) {
        model.screenPrivacy = choice
        if (choice.blocked) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(choice.recentsPicture)
    }
    private fun changeScreenPrivacy(choice: ScreenPrivacy) {
        applyScreenPrivacy(choice)
        preferences().edit {
            putString(ScreenPrivacy.MODE, choice.storedMode)
            putBoolean(ScreenPrivacy.HIDE_FROM_RECENTS, choice.hideFromRecents)
        }
    }
    override fun onStop() {
        // A temporary choice ends when the person leaves, not when the screen turns.
        if (!isChangingConfigurations) model.screenPrivacy?.let { applyScreenPrivacy(it.afterLeaving()) }
        super.onStop()
    }
    /** The app has its own light and dark setting, so bar icons must follow it and not the phone's. */
    private fun matchSystemBars(dark: Boolean) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = SystemBarStyle.auto(transparent, transparent) { dark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
    override fun onResume() {
        super.onResume()
        model.lab.enterForeground()
        inspection.connect()
        resumed = true
    }
    override fun onDestroy() {
        inspection.disconnect()
        super.onDestroy()
    }
    override fun onPause() {
        model.lab.leaveForeground()
        inspection.disconnect()
        foregroundEpoch += 1
        resumed = false
        super.onPause()
    }
}

private const val PREFERENCES = "appearance_and_guidance"
private enum class Page(val title: String) {
    HOME("Home"), APPS("Apps"), ACTIVITY("Activity"), TOOLS("Tools"), SETTINGS("Settings")
}
@Composable private fun PageIcon(page: Page) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float,y1: Float,x2: Float,y2: Float) = drawLine(color,Offset(x1*u,y1*u),Offset(x2*u,y2*u),1.8f*u,StrokeCap.Round)
        fun path(vararg points: Float) {
            val p=Path(); p.moveTo(points[0]*u,points[1]*u)
            for(i in 2 until points.size step 2) p.lineTo(points[i]*u,points[i+1]*u)
            drawPath(p,color,style=stroke)
        }
        when(page) {
            Page.HOME -> path(3f,10f,12f,3f,21f,10f,19f,10f,19f,21f,14f,21f,14f,15f,10f,15f,10f,21f,5f,21f,5f,10f,3f,10f)
            Page.APPS -> for(x in listOf(4f,14f)) for(y in listOf(4f,14f)) path(x,y,x+6,y,x+6,y+6,x,y+6,x,y)
            Page.ACTIVITY -> path(2f,12f,6f,12f,9f,5f,13f,19f,16f,12f,22f,12f)
            Page.TOOLS -> { drawCircle(color,6f*u,Offset(10f*u,10f*u),style=stroke); line(14f,14f,21f,21f); line(7f,10f,13f,10f); line(10f,7f,10f,13f) }
            Page.SETTINGS -> { drawCircle(color,5f*u,Offset(12f*u,12f*u),style=stroke); for (i in 0..7) { val a=i*Math.PI/4; line((12+7*kotlin.math.cos(a)).toFloat(),(12+7*kotlin.math.sin(a)).toFloat(),(12+10*kotlin.math.cos(a)).toFloat(),(12+10*kotlin.math.sin(a)).toFloat()) } }
        }
    }
}

@Composable private fun AccessApp(lab: PolicyLab, resumed: Boolean, inspection: InspectionConnection, foregroundEpoch: Long,
    matchSystemBars: (Boolean) -> Unit, screenPrivacy: ScreenPrivacy, changeScreenPrivacy: (ScreenPrivacy) -> Unit) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var state by remember { mutableStateOf(lab.snapshot()) }
    var duration by remember(state.review?.id) { mutableStateOf(Duration.ONCE) }
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE) }
    var dark by remember(preferences) { mutableStateOf(preferences.getBoolean("dark_appearance", true)) }
    var accent by remember(preferences) {
        mutableStateOf(resolveAppearanceAccent(
            try { preferences.getString("accent_id", null) }
            catch (_: ClassCastException) { null }
        ))
    }
    var showSetup by rememberSaveable { mutableStateOf(!preferences.getBoolean("setup_complete", false)) }
    var setupStep by rememberSaveable { mutableIntStateOf(0) }
    var readiness by remember(foregroundEpoch) { mutableStateOf<ActivationReadiness?>(null) }
    var diagnostics by remember(foregroundEpoch) { mutableStateOf<SelfDiagnostics?>(null) }
    var support by remember(foregroundEpoch) { mutableStateOf(false) }
    LaunchedEffect(resumed) { if (!resumed) { diagnostics = null; readiness = null; support = false } }
    fun refresh() { state = lab.snapshot() }
    val helper = rememberHelperView()
    var helperOpen by rememberSaveable { mutableStateOf(false) }
    var helperSetup by remember { mutableStateOf(HelperSetup.read(context)) }
    val helperColors = if (dark) HelperColors.Dark else HelperColors.Light
    LaunchedEffect(helper, resumed) {
        var turn = 0
        while (resumed) {
            helper.refresh()
            if (turn++ % 4 == 0) helperSetup = HelperSetup.read(context)
            delay(250)
        }
    }
    LaunchedEffect(dark) { matchSystemBars(dark) }
    LaunchedEffect(lab, resumed) { refresh(); while (resumed) { delay(500); refresh() } }
    GoreeCloudExpressiveTheme(darkTheme = dark, accent = accent,
        dynamicWallpaperColors = false, reduceMotion = true) {
        if (support) {
            SupportScreen(onClose = { support = false }, readBuild = { inspection.inspect() })
        } else if (showSetup) {
            SetupScreen(setupStep, onBack = { setupStep = 0 }, onNext = {
                if (setupStep == 0) setupStep = 1 else {
                    preferences.edit { putBoolean("setup_complete", true) }
                    setupStep = 0
                    showSetup = false
                    page = Page.HOME
                }
            })
        } else if (coversApp(helper, helperOpen)) {
            HelperFlow(helper, helperSetup, helperColors, onOpen = { helperOpen = true }, onClose = { helperOpen = false; page = Page.HOME })
        } else {
        val helperHome = helper.running && page == Page.HOME
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
        if (expanded) NavigationRail(Modifier.statusBarsPadding().navigationBarsPadding(), containerColor = MaterialTheme.colorScheme.surface) {
            Spacer(Modifier.height(16.dp))
            Page.entries.forEach { p -> NavigationRailItem(selected = page == p, onClick = { page = p }, icon = { PageIcon(p) }, label = { Text(p.title) }) }
        }
        Scaffold(modifier = Modifier.weight(1f), containerColor = if (helperHome) helperColors.ground else MaterialTheme.colorScheme.background, bottomBar = {
            Column {
            if (helper.running && !helperHome) StopEverything(helperColors, Modifier.padding(horizontal = 16.dp), large = false) { helper.stop() }
            if (!expanded) {
            GoreeFloatingNavigationBar(
                destinations = Page.entries.map { p ->
                    GoreeDestination(id = p.name, label = p.title, icon = { PageIcon(p) })
                },
                selectedId = page.name,
                onDestinationSelected = { id -> page = Page.valueOf(id) }
            )
            }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (helperHome) RunningContent(helperColors, helper.status) { helper.stop() } else key(page) {
            Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Spacer(Modifier.height(10.dp))
                Text("Android Access", style = MaterialTheme.typography.headlineSmall)
                Text("LOCAL POLICY LAB · ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                Text("The demo uses made-up apps. Only your own computer can read real details, and only when you allow it.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (page) {
                    Page.HOME -> {
                        Button({ helperOpen = true }, Modifier.fillMaxWidth()) { Text("Connect your computer") }
                        Panel {
                            Text(if (state.mode == LabMode.ACTIVE) "Simulation active" else if (state.mode == LabMode.LOCKED && state.lockReason == LockReason.COLD_START) "Recovery required" else if (state.mode == LabMode.LOCKED) "Lockdown enabled" else "Ready to explore",
                                style = MaterialTheme.typography.headlineSmall)
                            Text("Access Guard · " + state.mode.name.lowercase())
                            if (state.mode == LabMode.LOCKED) Text(when (state.lockReason) {
                                LockReason.COLD_START -> "New app process. Confirm recovery before starting a fresh simulation. Previous grants cannot be restored."
                                LockReason.CLOCK -> "Clock anomaly detected. Recovery is blocked until the clock is valid."
                                LockReason.REVIEW_LIMIT -> "Review counter exhausted. Restart the app to recover safely."
                                else -> "All grants and pending reviews have been revoked."
                            }, style = MaterialTheme.typography.bodyMedium)
                            Text("${state.grants.size} active demo grants · ${state.events.size} recorded events")
                            when (state.mode) {
                                LabMode.STOPPED -> Button({ lab.start(); refresh() }, Modifier.fillMaxWidth(), enabled = state.foreground) { Text("Start simulation") }
                                LabMode.ACTIVE -> OutlinedButton({ lab.stop(); refresh() }, Modifier.fillMaxWidth()) { Text("Stop and revoke all") }
                                LabMode.LOCKED -> OutlinedButton({ lab.reset(); refresh() }, Modifier.fillMaxWidth(), enabled = state.foreground && state.now >= 0 && state.lockReason != LockReason.REVIEW_LIMIT) { Text(if (state.lockReason == LockReason.COLD_START) "Confirm recovery" else "Clear lockdown") }
                            }
                        }
                        Button({ lab.lockdown(); refresh() }, Modifier.fillMaxWidth(), enabled = state.mode != LabMode.LOCKED) { Text("Lockdown") }
                        OutlinedButton({ page = Page.APPS }, Modifier.fillMaxWidth()) { Text("Explore demo authorizations") }
                        if (state.grants.isNotEmpty() || state.review != null) {
                            OutlinedButton({ lab.revokeAll(); refresh() }, Modifier.fillMaxWidth()) { Text("Revoke all demo grants") }
                        }
                        var showSessions by remember(foregroundEpoch) { mutableStateOf(false) }
                        val sessions = visibleDemoSessions(state)
                        OutlinedButton({ refresh(); showSessions = true }, Modifier.fillMaxWidth(),
                            enabled = resumed && state.foreground) { Text("View demo sessions") }
                        if (showSessions && resumed && state.foreground) {
                            AlertDialog(
                                onDismissRequest = { showSessions = false },
                                title = { Text("Access Sessions") },
                                text = {
                                    Column(Modifier.verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Read-only fictional grant overview. Not Android permissions.")
                                        Text("Active demo sessions: ${sessions.size}",
                                            style = MaterialTheme.typography.titleMedium)
                                        if (sessions.isEmpty()) Text("No active demo sessions.")
                                        else sessions.forEach { session ->
                                            HorizontalDivider()
                                            Text(session.client.label, style = MaterialTheme.typography.titleSmall)
                                            Text(session.capability.title)
                                            Text(if (session.once) "One operation remaining" else "Temporary demo session")
                                            Text("Expires in ${session.remainingSeconds / 60}m ${session.remainingSeconds % 60}s",
                                                style = MaterialTheme.typography.labelMedium)
                                        }
                                        Text("Sessions are ordered by nearest expiry. Pausing the app revokes demo grants.",
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                confirmButton = { TextButton({ showSessions = false }) { Text("Close sessions") } }
                            )
                        }
                        Text("Recent activity", style = MaterialTheme.typography.titleLarge)
                        if (state.events.isEmpty()) Text("No events yet. Start a simulation to explore.")
                        state.events.take(3).forEach { Text(it.message) }
                    }
                    Page.APPS -> {
                        Text("Fictional clients", style = MaterialTheme.typography.titleLarge)
                        if (state.mode != LabMode.ACTIVE) Text("Start the simulation on Home to approve a demo capability.")
                        var search by remember(foregroundEpoch) { mutableStateOf("") }
                        OutlinedTextField(value = search, onValueChange = { search = it.take(120) },
                            label = { Text("Find fictional clients") }, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false), singleLine = true)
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
                                            enabled = state.foreground && state.mode == LabMode.ACTIVE) { Text("Review") }
                                        else OutlinedButton({ lab.revoke(client, cap); refresh() }) { Text("Revoke") }
                                        TextButton({ lab.read(client, cap); refresh() }, enabled = state.foreground && state.mode == LabMode.ACTIVE) { Text("Test read") }
                                    }

                                }
                            }
                        }
                    }
                    Page.ACTIVITY -> {
                        Text("Access Timeline", style = MaterialTheme.typography.titleLarge)
                        Text("Up to $DEMO_EVENT_LIMIT in-memory fictional events. No device or app data is collected.")
                        Text("History capacity: ${state.events.size} of $DEMO_EVENT_LIMIT",
                            style = MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(
                            progress = { state.events.size.toFloat() / DEMO_EVENT_LIMIT },
                            modifier = Modifier.fillMaxWidth()
                        )
                        var confirmingHistoryClear by remember(foregroundEpoch) { mutableStateOf(false) }
                        var historyStatus by remember(foregroundEpoch) { mutableStateOf<String?>(null) }
                        val canClearHistory = resumed && state.foreground && state.mode == LabMode.STOPPED &&
                            state.grants.isEmpty() && state.review == null && state.events.isNotEmpty()
                        OutlinedButton({ confirmingHistoryClear = true }, Modifier.fillMaxWidth(),
                            enabled = canClearHistory) { Text("Clear demo history") }
                        Text("History can be cleared only while the simulation is stopped and recovery is complete. A local clearing record remains.",
                            style = MaterialTheme.typography.bodySmall)
                        historyStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (confirmingHistoryClear && canClearHistory) {
                            AlertDialog(
                                onDismissRequest = { confirmingHistoryClear = false },
                                title = { Text("Clear fictional history?") },
                                text = { Text("Remove previous in-memory demo events? This does not change permissions, grants or recovery. A clearing record remains.") },
                                confirmButton = { TextButton({
                                    historyStatus = if (lab.clearStoppedDemoHistory()) "Demo history cleared." else "History unchanged; clearing is unavailable."
                                    confirmingHistoryClear = false
                                    refresh()
                                }) { Text("Clear history") } },
                                dismissButton = { TextButton({ confirmingHistoryClear = false }) { Text("Keep history") } }
                            )
                        }
                        LaunchedEffect(canClearHistory) { if (!canClearHistory) confirmingHistoryClear = false }
                        var timelineFilter by remember(foregroundEpoch) { mutableStateOf(TimelineFilter.ALL) }
                        var timelineQuery by remember(foregroundEpoch) { mutableStateOf("") }
                        var choosingFilter by remember(foregroundEpoch) { mutableStateOf(false) }
                        OutlinedTextField(
                            value = timelineQuery,
                            onValueChange = { timelineQuery = it.take(TIMELINE_QUERY_LIMIT) },
                            label = { Text("Search demo events") },
                            supportingText = { Text("Search messages, categories or #event numbers. Not saved.") },
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedButton({ choosingFilter = true }, Modifier.fillMaxWidth()) {
                            Text("Filter: ${timelineFilter.label}")
                        }
                        if (choosingFilter && resumed) {
                            AlertDialog(
                                onDismissRequest = { choosingFilter = false },
                                title = { Text("Event category") },
                                text = {
                                    Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                                        TimelineFilter.entries.forEach { option ->
                                            Row(
                                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                    .selectable(selected = timelineFilter == option, role = Role.RadioButton,
                                                        onClick = { timelineFilter = option; choosingFilter = false }),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(selected = timelineFilter == option, onClick = null)
                                                Text("${option.label} (${state.events.count(option::includes)})",
                                                    Modifier.padding(start = 12.dp))
                                            }
                                        }
                                    }
                                },
                                confirmButton = { TextButton({ choosingFilter = false }) { Text("Cancel") } }
                            )
                        }
                        val visible = selectTimelineEvents(state.events, timelineFilter, timelineQuery)
                        Text("Showing ${visible.size} of ${state.events.size} demo events", style = MaterialTheme.typography.labelMedium)
                        if (timelineFilter != TimelineFilter.ALL || timelineQuery.isNotEmpty()) {
                            TextButton({ timelineFilter = TimelineFilter.ALL; timelineQuery = "" }) {
                                Text("Reset timeline filters")
                            }
                        }
                        if (visible.isEmpty()) Text(if (state.events.isEmpty()) "No demo events yet." else "No matching demo events.")
                        visible.forEach { event ->
                            Panel {
                                Text("#${event.sequence} · " + event.kind.name.lowercase().replaceFirstChar { it.uppercase() },
                                    color = MaterialTheme.colorScheme.primary)
                                Text(event.message)
                            }
                        }
                    }
                    Page.TOOLS -> {
                        Text("Access Doctor", style = MaterialTheme.typography.titleLarge)
                        Button({ diagnostics = inspection.inspect(); refresh() }, Modifier.fillMaxWidth(), enabled = resumed) { Text("Refresh diagnostics") }
                        Text("Inspect this app's installed build and permission count.", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton({
                            readiness = ActivationEnvironment.inspect(context)
                        }, Modifier.fillMaxWidth(), enabled = resumed) { Text("Activation readiness") }
                        Panel {
                            Text("Environment")
                            Text("Android API ${Build.VERSION.SDK_INT}")
                            Text("Backend: in-memory simulation")
                            Text("Local inspection service: " + inspection.state.name.lowercase())
                            if (inspection.state == InspectionConnection.State.UNAVAILABLE) TextButton({ inspection.connect() }) { Text("Retry local connection") }
                            Text("Network: not requested")
                            Text("System privilege: only through the computer helper")
                            Text("Computer helper: " + if (helper.running) "running, read only" else "not running")
                            Text("Starting without a computer: not available")
                            Text("Recovery gate: " + if (state.mode == LabMode.LOCKED) "locked" else "cleared for this process")
                            Text("Active grants: ${state.grants.size} · Pending reviews: ${if (state.review == null) 0 else 1}")
                            Text("Security events: ${state.events.count { it.kind == EventKind.SECURITY || it.kind == EventKind.DENIED }}")
                        }

                    }
                    Page.SETTINGS -> {
                        Text("Preferences", style = MaterialTheme.typography.titleLarge)
                        Button({ lab.stop(); refresh(); support = true }, Modifier.fillMaxWidth()) { Text("Support") }
                        Panel {
                            Row(
                                Modifier.fillMaxWidth().toggleable(value = dark, role = Role.Switch, onValueChange = { chosen ->
                                    preferences.edit { putBoolean("dark_appearance", chosen) }
                                    dark = chosen
                                }).padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Dark appearance", Modifier.weight(1f))
                                Switch(checked = dark, onCheckedChange = null)
                            }
                            Text(if (dark) "Current appearance: Dark" else "Current appearance: Light",
                                style = MaterialTheme.typography.bodySmall)
                            var choosingAccent by remember { mutableStateOf(false) }
                            Text("Current accent: ${accent.name}", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton({ choosingAccent = true }, Modifier.fillMaxWidth()) {
                                Text("Choose accent")
                            }
                            if (choosingAccent && resumed) {
                                AlertDialog(
                                    onDismissRequest = { choosingAccent = false },
                                    title = { Text("Shared accent") },
                                    text = {
                                        Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                                            GoreeAccent.entries.forEach { option ->
                                                Row(
                                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                        .selectable(selected = accent == option, role = Role.RadioButton,
                                                            onClick = {
                                                                preferences.edit { putString("accent_id", option.id) }
                                                                accent = option
                                                                choosingAccent = false
                                                            }),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(selected = accent == option, onClick = null)
                                                    Text(option.name, Modifier.padding(start = 12.dp))
                                                }
                                            }
                                        }
                                    },
                                    confirmButton = { TextButton({ choosingAccent = false }) { Text("Cancel") } }
                                )
                            }
                            LaunchedEffect(resumed) { if (!resumed) choosingAccent = false }
                            Text("Appearance, screenshot choices and setup completion are stored only on this device.",
                                style = MaterialTheme.typography.bodySmall)
                            Text("Demo grants and pending reviews are revoked when the app pauses. Lockdown survives screen recreation. Every fresh process requires recovery before starting. No grants or event history are persisted.")
                            Text("No accounts, telemetry or cloud sync. The computer helper only reads, and stops when you say so.")
                            OutlinedButton({ lab.stop(); refresh(); setupStep = 0; showSetup = true }, Modifier.fillMaxWidth()) { Text("Revisit setup guide") }
                        }
                        Panel { ScreenPrivacyChoices(screenPrivacy, Build.VERSION.SDK_INT >= 33, changeScreenPrivacy) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            }
            }
        }
        }
        }
        if (resumed && page == Page.TOOLS && readiness != null) {
            readiness?.let { info ->
                AlertDialog(onDismissRequest = { readiness = null },
                    title = { Text("Activation readiness") },
                    text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Read-only check for starting without a computer, which is not available yet. To use a computer, choose Connect your computer on Home.")
                        Text("Android API: ${info.api}")
                        Text("Debugging restriction: " + when (info.debuggingRestricted) {
                            Observation.YES -> "reported by Android"
                            Observation.NO -> "not reported for this user"
                            Observation.UNKNOWN -> "unknown"
                        })
                        Text("Managed profile: " + info.managedProfile.name.lowercase())
                        Text("Debugging enabled and pairing status: not verified")
                        Text(when (info.block) {
                            ActivationBlock.UNSUPPORTED_ANDROID -> "Blocked: unsupported Android version"
                            ActivationBlock.POLICY_RESTRICTED -> "Blocked: device or user policy restricts debugging"
                            ActivationBlock.MANAGED_PROFILE -> "Blocked: managed profile is not qualified"
                            ActivationBlock.POLICY_UNKNOWN -> "Blocked: policy could not be determined"
                            ActivationBlock.BACKEND_NOT_IMPLEMENTED -> "Blocked: activation backend not implemented"
                        }, color = MaterialTheme.colorScheme.error)
                        Text("Wireless and USB activation require separate implementation and explicit user authorization. Existing root is not probed.")
                    } },
                    confirmButton = { TextButton({ readiness = null }) { Text("Close readiness") } })
            }
        }
        if (resumed && page == Page.TOOLS && diagnostics != null) {
            AlertDialog(onDismissRequest = { diagnostics = null },
                title = { Text("Local app inspection") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inspects Android Access only. No other apps, identifiers, network or files.")
                    when (val info = diagnostics) {
                        is SelfDiagnostics.Available -> {
                            Text("Installed build: ${info.version} (${info.code})")
                            Text("Runtime API: ${info.runtimeApi} · Target API: ${info.targetApi}")
                            Text("Minimum API: ${info.minApi}")
                            Text("Declared permissions: ${info.permissionCount}")
                            Text(if (info.debuggable) "Debug candidate" else "Non-debuggable build")
                        }
                        is SelfDiagnostics.Unavailable -> Text("App inspection unavailable.")
                        null -> Unit
                    }
                } },
                confirmButton = { TextButton({ diagnostics = null }) { Text("Close inspection") } })
        }
        if (resumed && state.foreground && state.mode == LabMode.ACTIVE && state.review == null) {
            state.lastResult?.let { result ->
                AlertDialog(
                    onDismissRequest = { lab.clearResult(); refresh() },
                    title = { Text(if (result is DemoResult.Allowed) "Fictional result" else "Demo read denied") },
                    text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(result.client.label)
                        Text(result.capability.title)
                        when (result) {
                            is DemoResult.Denied -> Text(result.reason.explanation, color = MaterialTheme.colorScheme.error)
                            is DemoResult.Allowed -> {
                                when (val payload = result.payload) {
                                    is DemoPayload.Device -> Text("${payload.model} · sample API ${payload.api}")
                                    is DemoPayload.Package -> Text("${payload.name} · ${payload.version}")
                                }
                                Text(if (result.consumed) "One-use grant consumed" else "Temporary grant remains active")
                            }
                        }
                        Text("Synthetic demonstration only.", style = MaterialTheme.typography.bodySmall)
                    } },
                    confirmButton = { TextButton({ lab.clearResult(); refresh() }) { Text("Dismiss result") } }
                )
            }
        }
        state.review?.takeIf { resumed && state.foreground }?.let { review ->
            AlertDialog(onDismissRequest = { lab.cancelReview(review.id); refresh() }, title = { Text("Review demo request") },
                text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(review.client.label)
                    Text(review.capability.title)
                    Text("This authorizes only a fictional read inside the local simulation.")
                    Text("Review expires in " + (((review.expiresAt - state.now).coerceAtLeast(0) + 999) / 1000) + " seconds")
                    Column(Modifier.selectableGroup()) {
                        Duration.entries.forEach { option ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .selectable(selected = duration == option, role = Role.RadioButton,
                                        onClick = { duration = option }),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = duration == option, onClick = null)
                                Text(option.title, Modifier.padding(start = 12.dp))
                            }
                        }
                    }
                } }, confirmButton = { TextButton({
                    lab.approve(review.id, duration); refresh()
                }, enabled = state.foreground && state.mode == LabMode.ACTIVE) { Text("Approve demo") } },
                dismissButton = { TextButton({ lab.denyReview(review.id); refresh() }) { Text("Deny") } })
        }
        }
    }
}

@Composable private fun SetupScreen(step: Int, onBack: () -> Unit, onNext: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp, vertical = 24.dp)
            .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("ANDROID ACCESS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { (step + 1) / 2f }, modifier = Modifier.fillMaxWidth())
            Text("Step ${step + 1} of 2", style = MaterialTheme.typography.labelMedium)
            if (step == 0) {
                Text("Your access. Your control.", style = MaterialTheme.typography.headlineLarge)
                Text("See and control what gets access to your phone.", style = MaterialTheme.typography.bodyLarge)
                Text("Try a demo with made-up apps, or let your own computer read three real details over USB.")
                Text("No account or network connection is required.")
            } else {
                Text("Explore safely", style = MaterialTheme.typography.headlineLarge)
                Text("Home: connect your computer, or confirm recovery and start a simulation.")
                Text("Apps: review a fictional capability and try a single read.")
                Text("Tools: inspect Android Access's own installed build.")
                Text("Pausing the app revokes demo grants. You can revisit this guide in Settings.")
            }
            Button(onNext, Modifier.fillMaxWidth()) { Text(if (step == 0) "Continue setup" else "Finish setup") }
            if (step == 1) TextButton(onBack, Modifier.fillMaxWidth()) { Text("Back") }
        }
    }
}

@Composable private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
