package com.goreecloud.androidaccess

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Filled
import com.goreecloud.androidaccess.helper.Heading
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.HelperSetup
import com.goreecloud.androidaccess.helper.Outlined
import com.goreecloud.androidaccess.helper.WidgetPlace
import com.goreecloud.androidaccess.helper.plug
import com.goreecloud.ui.material3.GoreeAccent

/** Only real access. Practice has its own page. */
@Composable internal fun HomePage(colors: HelperColors, setup: HelperSetup, practicing: Boolean, onConnect: () -> Unit, onPractice: () -> Unit, onStopPractice: () -> Unit) {
    AppPage {
        PhoneTitle(colors, "Android Access", "Nothing has access")
        Art(152, Modifier.padding(top = 4.dp)) { unit ->
            line("M88 80C122 152 212 172 242 116C262 76 216 52 204 94C190 152 282 174 380 126l400 -196", colors.cable, 10f)
            rotate(-28f, Offset(72 * unit, 48 * unit)) {
                plug(colors.cable, 72 * unit, 16 * unit)
                line("M72 74v14", colors.cable, 10f)
            }
        }
        MainButton(colors, "Connect your computer", Modifier.padding(top = 12.dp, bottom = 14.dp).tipTarget(Tip.CONNECT, "Connect your computer", onConnect), onClick = onConnect)
        Fact(colors, "Your computer", if (setup.cable) "Plugged in" else "Unplugged", height = 72.dp) { Sign(Signs.COMPUTER, colors.mint, 36.dp) }
        Fact(colors, "Other apps", "Not possible yet", height = 72.dp) { Sign(Signs.APPS, colors.mint, 36.dp) }
        if (practicing) Fact(colors, "Practice is running", detail = "Made-up apps only", height = 72.dp,
            after = { SmallButton("Stop", colors.cableText, onStopPractice) }) { PracticeSign(colors) }
        else Fact(colors, "Practice first", "Try it", height = 72.dp, valueColor = colors.cableText, onClick = onPractice) { PracticeSign(colors) }
    }
}

@Composable private fun PracticeSign(colors: HelperColors) = Canvas(Modifier.size(36.dp)) {
    scale(size.width / 24.dp.toPx(), Offset.Zero) {
        drawCircle(colors.cable, 9.5.dp.toPx(), Offset(12.dp.toPx(), 12.dp.toPx()), style = Stroke(2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.6.dp.toPx(), 3.4.dp.toPx()))))
        filled("M10 8.5l5.5 3.5-5.5 3.5z", colors.cable)
    }
}

// Activity

/** Kept in memory only. A person can clear it once practice has stopped. */
@Composable internal fun ActivityPage(colors: HelperColors, state: Snapshot, onStart: () -> Unit, onClear: () -> Unit) {
    var filter by remember { mutableStateOf(TimelineFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    val mayClear = state.foreground && state.mode == LabMode.STOPPED && state.grants.isEmpty() && state.review == null
    if (state.events.isEmpty()) return AppPage({ Filled(colors, "Start practice", onStart) }) {
        Heading("Activity", Modifier.padding(top = 16.dp))
        Art(240) {
            line("M-34 140C36 70 126 66 160 128C184 174 136 208 112 172C86 126 186 40 268 104C306 134 328 152 376 140l400 -100", colors.cable, 7f, dots = true)
        }
        Text("Nothing has happened yet", Modifier.padding(top = 24.dp).semantics { heading() }, color = colors.text, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
        Words("Start practice, and every yes and no shows up here.", colors, Modifier.padding(top = 12.dp), large = true)
    }
    AppPage {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Heading("Activity", Modifier.weight(1f))
            Words("${state.events.size} of $DEMO_EVENT_LIMIT", colors)
        }
        Words("From practice. Gone when the app closes.", colors, Modifier.padding(top = 4.dp))
        BasicTextField(query, { query = it.take(TIMELINE_QUERY_LIMIT) }, Modifier.fillMaxWidth().padding(top = 16.dp).semantics { contentDescription = "Search activity" },
            textStyle = TextStyle(color = colors.text, fontSize = 18.sp, lineHeight = 26.sp), singleLine = true, cursorBrush = SolidColor(colors.mint),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false)) { field ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).drawBehind { underline(colors) }, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Sign(Signs.SEARCH, colors.soft, 24.dp)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search", color = colors.soft, fontSize = 18.sp)
                    field()
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TimelineFilter.entries.forEach { choice ->
                Box(Modifier.heightIn(min = 48.dp).selectable(filter == choice, role = Role.Tab) { filter = choice }
                    .drawBehind { if (filter == choice) drawLine(colors.cable, Offset(0f, size.height - 2.dp.toPx()), Offset(size.width, size.height - 2.dp.toPx()), 4.dp.toPx()) }
                    .padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                    Text(choice.label, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        val shown = selectTimelineEvents(state.events, filter, query)
        if (shown.isEmpty()) Words("Nothing here matches.", colors, Modifier.padding(top = 28.dp, bottom = 20.dp), large = true)
        Column(Modifier.padding(top = 12.dp)) {
            shown.forEach { event ->
                Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).drawBehind { line("M24 0V${size.height / 1.dp.toPx()}", colors.cable, 7f, dots = true) }
                    .semantics(mergeDescendants = true) {}.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    EventSign(colors, event.kind)
                    Text(event.message, Modifier.weight(1f), color = colors.text, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
                    Text("${event.sequence}", color = colors.soft, fontSize = 15.sp)
                }
            }
        }
        if (mayClear) TextButton({ confirming = true }, Modifier.padding(top = 8.dp).heightIn(min = 48.dp), contentPadding = PaddingValues(0.dp)) {
            Text("Clear this list", color = colors.cableText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        } else Words("Stop practice to clear this list", colors, Modifier.padding(top = 18.dp))
    }
    LaunchedEffect(mayClear) { if (!mayClear) confirming = false }
    if (confirming && mayClear) AlertDialog({ confirming = false },
        title = { Text("Clear this list?") },
        text = { Text("One new entry will say that you cleared it. Nothing else changes.") },
        confirmButton = { TextButton({ onClear(); confirming = false }) { Text("Clear") } },
        dismissButton = { TextButton({ confirming = false }) { Text("Keep") } })
}

internal fun DrawScope.underline(colors: HelperColors) =
    drawLine(colors.track, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx())

@Composable private fun EventSign(colors: HelperColors, kind: EventKind) = Canvas(Modifier.padding(start = 4.dp).size(40.dp)) {
    val (behind, over, data) = when (kind) {
        EventKind.ALLOWED -> Triple(colors.mint, colors.onMint, "M7 12.5l3.5 3.5L17 8.5")
        EventKind.GRANTED -> Triple(colors.cable, colors.onCable, "M9 4v5M15 4v5M7 9h10v3a5 5 0 0 1-10 0zM12 17v3")
        EventKind.DENIED -> Triple(colors.stop, colors.onStop, "M8 8l8 8M16 8l-8 8")
        EventKind.SECURITY -> Triple(colors.mint, colors.onMint, "M7 11h10v7H7zM9 11V8.5a3 3 0 0 1 6 0V11")
        EventKind.CONSENT -> Triple(colors.track, colors.text, "M9 4v5M15 4v5M7 9h10v3a5 5 0 0 1-10 0zM12 17v3")
        EventKind.LIFECYCLE -> Triple(colors.track, colors.text, "M12 5v7M8 7.5a6 6 0 1 0 8 0")
    }
    drawCircle(behind)
    scale(size.width / 24.dp.toPx(), Offset.Zero) { line(data, over, 2.2f) }
}

// Tools

/** What this app can see about itself. Null while its own check has not answered yet. */
@Composable internal fun ToolsPage(colors: HelperColors, own: SelfDiagnostics?, helperRunning: Boolean, onCheck: () -> Unit, onWhy: () -> Unit) {
    val context = LocalContext.current
    val app = own as? SelfDiagnostics.Available
    AppPage({ Outlined(colors, "Check again", onClick = onCheck) }) {
        Heading(when (own) { null -> "Checking"; is SelfDiagnostics.Available -> "All good"; else -> "No answer" }, Modifier.padding(top = 16.dp))
        Art(148) {
            line("M-34 86h112l18-36 30 74 30-104 28 84 14-18h74", if (own is SelfDiagnostics.Unavailable) colors.track else colors.cable, 10f)
            block(colors.cable, 262f, 64f, 38f, 44f, 10f); block(colors.cable, 294f, 75f, 28f, 22f, 3f)
            block(colors.mint, 314f, 36f, 90f, 100f, 24f)
        }
        if (own is SelfDiagnostics.Unavailable) Words("The app could not check itself. Try again in a moment.", colors, Modifier.padding(bottom = 8.dp), large = true)
        @Composable fun line(title: String, value: String?) = Fact(colors, title, value ?: "Not known") { if (value == null) Missing(colors) else Good(colors) }
        line("Android version", Build.VERSION.RELEASE)
        line("This app", app?.version)
        line("Permissions", app?.permissionCount?.toString())
        line("Internet", "Never asked for".takeIf { !asksForInternet(context) })
        line("Computer helper", if (helperRunning) "Running" else "Off")
        Fact(colors, "Start without a computer", "Not yet", onClick = onWhy, after = { Sign(Signs.NEXT, colors.soft, 20.dp) }) { Missing(colors) }
    }
}

private fun asksForInternet(context: Context) = context.checkSelfPermission(Manifest.permission.INTERNET) == PackageManager.PERMISSION_GRANTED

/** Why a computer is needed for now, from what Android says about this phone. */
@Composable internal fun WithoutComputerPage(colors: HelperColors, readiness: ActivationReadiness, onBack: () -> Unit, onConnect: () -> Unit) {
    BackHandler { onBack() }
    AppPage({
        Outlined(colors, "Back", onClick = onBack)
        Filled(colors, "Connect", onConnect)
    }) {
        Art(250) {
            line("M-34 194h70l12-22 18 44 18-44 12 22h40", colors.cable, 7f, dots = true)
            line("M126 170a34 34 0 0 1 0 48M144 152a60 60 0 0 1 0 84", colors.track, 9f)
            block(colors.mint, 206f, 0f, 136f, 230f, 30f)
            line("M230 116l18 17-18 17M256 162h20", colors.onMint, 10f)
        }
        Heading("Not possible yet", Modifier.padding(top = 20.dp))
        Words("For now, only your own computer can start the helper, over USB.", colors, Modifier.padding(top = 14.dp, bottom = 12.dp), large = true)
        @Composable fun line(good: Observation, yes: String, no: String, unknown: String) =
            Fact(colors, when (good) { Observation.YES -> yes; Observation.NO -> no; Observation.UNKNOWN -> unknown }) { if (good == Observation.YES) Good(colors) else Missing(colors) }
        line(if (readiness.api >= 30) Observation.YES else Observation.NO, "Android is new enough", "Android is too old", "")
        line(readiness.debuggingRestricted.opposite(), "Debugging is allowed here", "Debugging is blocked here", "Android didn't say if debugging is allowed")
        line(readiness.managedProfile.opposite(), "Not a work profile", "This is a work profile", "Android didn't say if this is a work profile")
        line(Observation.NO, "", "Wireless start in the app", "")
    }
}

internal fun Observation.opposite() = when (this) {
    Observation.YES -> Observation.NO
    Observation.NO -> Observation.YES
    Observation.UNKNOWN -> Observation.UNKNOWN
}

// Settings

@Composable internal fun SettingsPage(colors: HelperColors, dark: Boolean, onDark: (Boolean) -> Unit, accent: GoreeAccent, onAccent: (GoreeAccent) -> Unit,
    privacy: ScreenPrivacy, onPrivacy: (ScreenPrivacy) -> Unit, onSupport: () -> Unit, onGuide: () -> Unit,
    widgetPlace: WidgetPlace, onWidget: () -> Unit, onTips: () -> Unit) {
    AppPage {
        Heading("Settings", Modifier.padding(top = 16.dp, bottom = 26.dp))
        Section("Look", colors)
        SwitchLine(colors, "Dark", dark, onDark)
        Text("Color", Modifier.padding(top = 10.dp, bottom = 12.dp), color = colors.text, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
        Column(Modifier.selectableGroup()) { appAccents.chunked(if (largeWords) 2 else 4).forEach { line -> Row(Modifier.fillMaxWidth()) {
            line.forEach { choice ->
                Column(Modifier.weight(1f).selectable(accent == choice, role = Role.RadioButton) { onAccent(choice) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(54.dp).then(if (accent == choice) Modifier.border(3.dp, colors.text, CircleShape) else Modifier).padding(7.dp)
                        .background(accentColor(choice, dark), CircleShape))
                    Text(choice.name, color = colors.soft, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 1)
                }
            }
        } } }
        Box(Modifier.padding(top = 6.dp).then(if (widgetPlace == WidgetPlace.OFFERED) Modifier.tipTarget(Tip.WIDGET, "Add the home screen widget", onWidget) else Modifier)) {
            Fact(colors, "Home screen widget", when (widgetPlace) { WidgetPlace.OFFERED -> "Add"; WidgetPlace.ADDED -> "Added"; WidgetPlace.BY_HAND -> "" },
                detail = if (widgetPlace == WidgetPlace.BY_HAND) "Hold an empty spot on your home screen to add it" else "",
                valueColor = if (widgetPlace == WidgetPlace.OFFERED) colors.cableText else colors.soft,
                onClick = onWidget.takeIf { widgetPlace == WidgetPlace.OFFERED }) {}
        }
        Section("Screenshots", colors, Modifier.padding(top = 32.dp))
        Text("Also covers screen recording and sharing.", Modifier.padding(top = 2.dp, bottom = 6.dp), color = colors.soft, fontSize = 15.sp, lineHeight = 21.sp)
        Column(Modifier.selectableGroup()) {
            ScreenshotMode.entries.forEach { mode ->
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).selectable(privacy.mode == mode, role = Role.RadioButton) { onPrivacy(privacy.copy(mode = mode)) }
                    .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    ChoiceDot(colors, privacy.mode == mode)
                    Column {
                        Text(mode.title, color = colors.text, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
                        Text(mode.detail, color = colors.soft, fontSize = 15.sp, lineHeight = 21.sp)
                    }
                }
            }
        }
        // It changes nothing while screenshots are blocked, and Android 12 and earlier cannot separate the two.
        if (privacy.mode == ScreenshotMode.ALWAYS) {
            if (Build.VERSION.SDK_INT >= 33) SwitchLine(colors, "Hide in recent apps", privacy.hideFromRecents) { onPrivacy(privacy.copy(hideFromRecents = it)) }
            else Words("On this Android version, the picture in recent apps is shown too.", colors, Modifier.padding(vertical = 8.dp))
        }
        Section("AI", colors, Modifier.padding(top = 30.dp))
        Fact(colors, "This app uses no AI yet") { Sign(Signs.NONE, colors.soft, 26.dp) }
        Section("Help", colors, Modifier.padding(top = 22.dp))
        Fact(colors, "Support", onClick = onSupport, after = { Sign(Signs.NEXT, colors.soft, 20.dp) }) { Sign(Signs.BUG, colors.mint, 26.dp) }
        Fact(colors, "See the setup guide again", onClick = onGuide, after = { Sign(Signs.NEXT, colors.soft, 20.dp) }) { Sign(Signs.FLAG, colors.mint, 26.dp) }
        Fact(colors, "Show the tips again", onClick = onTips) { Sign(Signs.PLUG, colors.mint, 26.dp) }
        Row(Modifier.padding(top = 26.dp, bottom = 12.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Image(painterResource(R.drawable.ic_app_mark), null, Modifier.size(56.dp))
            Column {
                Text("Android Access", color = colors.text, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                Text("${BuildConfig.VERSION_NAME}, still in development", color = colors.soft, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
    }
}
