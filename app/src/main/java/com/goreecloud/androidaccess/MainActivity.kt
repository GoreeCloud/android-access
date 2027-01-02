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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.goreecloud.ui.material3.GoreeDestination
import com.goreecloud.ui.material3.GoreeFloatingNavigationBar
import com.goreecloud.ui.material3.GoreeCloudExpressiveTheme
import com.goreecloud.androidaccess.helper.AccessWidget
import com.goreecloud.androidaccess.helper.HelperFlow
import com.goreecloud.androidaccess.helper.HelperSetup
import com.goreecloud.androidaccess.helper.RunningContent
import com.goreecloud.androidaccess.helper.StopEverything
import com.goreecloud.androidaccess.helper.coversApp
import com.goreecloud.androidaccess.helper.rememberHelperView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    private fun endTemporaryChoice() {
        model.screenPrivacy?.let { if (it != it.afterLeaving()) applyScreenPrivacy(it.afterLeaving()) }
    }
    /** At once. A busy phone can take seconds to stop the app, and the person may be back by then. */
    override fun onUserLeaveHint() {
        endTemporaryChoice()
        super.onUserLeaveHint()
    }
    override fun onStop() {
        // For every other way of leaving, such as the screen turning off. Not when the screen only turns.
        if (!isChangingConfigurations) endTemporaryChoice()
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

internal const val PREFERENCES = "appearance_and_guidance"
internal const val DARK = "dark_appearance"
internal const val SETUP_COMPLETE = "setup_complete"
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
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE) }
    var dark by remember(preferences) { mutableStateOf(preferences.getBoolean(DARK, true)) }
    var accent by remember(preferences) {
        mutableStateOf(resolveAppearanceAccent(
            try { preferences.getString("accent_id", null) }
            catch (_: ClassCastException) { null }
        ))
    }
    var showSetup by rememberSaveable { mutableStateOf(!preferences.getBoolean(SETUP_COMPLETE, false)) }
    var setupStep by rememberSaveable { mutableIntStateOf(0) }
    var own by remember(foregroundEpoch) { mutableStateOf<SelfDiagnostics?>(null) }
    var readiness by remember(foregroundEpoch) { mutableStateOf<ActivationReadiness?>(null) }
    var support by remember(foregroundEpoch) { mutableStateOf(false) }
    fun refresh() { state = lab.snapshot() }
    fun open(next: Page) { page = next; readiness = null }
    fun practice() { lab.practice(); refresh(); open(Page.APPS) }
    val helper = rememberHelperView()
    var helperOpen by rememberSaveable { mutableStateOf(false) }
    var helperSetup by remember { mutableStateOf(HelperSetup.read(context)) }
    val colors = remember(accent, dark) { appColors(accent, dark) }
    val tips = remember { TipTargets() }
    var seenTips by remember(preferences) { mutableStateOf(Tip.restore(preferences.all[Tip.SEEN])) }
    fun remember(seen: Set<Tip>) {
        seenTips = seen
        preferences.edit { putStringSet(Tip.SEEN, seen.map { it.name }.toSet()) }
    }
    var widgetPlace by remember { mutableStateOf(AccessWidget.place(context)) }
    LaunchedEffect(helper, resumed) {
        var turn = 0
        while (resumed) {
            helper.refresh()
            if (turn++ % 4 == 0) {
                helperSetup = HelperSetup.read(context)
                widgetPlace = AccessWidget.place(context)
            }
            delay(250)
        }
    }
    LaunchedEffect(dark) { matchSystemBars(dark) }
    LaunchedEffect(lab, resumed) { refresh(); while (resumed) { delay(500); refresh() } }
    GoreeCloudExpressiveTheme(darkTheme = dark, accent = accent, dynamicWallpaperColors = false, reduceMotion = true) {
        // The shared theme, with this app's own ground and words.
        val shared = MaterialTheme.colorScheme
        MaterialTheme(shared.copy(primary = colors.mint, onPrimary = colors.onMint, secondary = colors.mint, onSecondary = colors.onMint,
            secondaryContainer = colors.mint, onSecondaryContainer = colors.onMint, background = colors.ground, onBackground = colors.text,
            onSurface = colors.text, onSurfaceVariant = colors.soft), MaterialTheme.shapes,
            // The approved drawings set words without extra space between letters.
            MaterialTheme.typography.run { copy(bodyLarge = bodyLarge.copy(letterSpacing = 0.sp), labelLarge = labelLarge.copy(letterSpacing = 0.sp)) }) {
            val review = state.review
            when {
                support -> SupportScreen(colors, onClose = { support = false }, readBuild = { inspection.inspect() })
                showSetup -> SetupGuide(colors, setupStep, { setupStep = it }) { practiceNext ->
                    preferences.edit { putBoolean(SETUP_COMPLETE, true) }
                    AccessWidget.refresh(context)
                    setupStep = 0
                    showSetup = false
                    if (practiceNext) practice() else open(Page.HOME)
                }
                coversApp(helper, helperOpen) -> HelperFlow(helper, helperSetup, colors, onOpen = { helperOpen = true },
                    onClose = { helperOpen = false; open(Page.HOME) })
                review != null && state.foreground -> AskScreen(colors, review, state.now, { lab.approve(review.id, it); refresh() }, { lab.denyReview(review.id); refresh() })
                else -> CompositionLocalProvider(LocalTipTargets provides tips) { BoxWithConstraints(Modifier.fillMaxSize()) {
                    val expanded = maxWidth >= 600.dp
                    val due = Tip.due(when (page) {
                        Page.HOME -> Tip.CONNECT.takeIf { state.mode != LabMode.ACTIVE }
                        Page.APPS -> Tip.UNPLUG
                        Page.SETTINGS -> Tip.WIDGET
                        else -> null
                    }, seenTips, helper.running)
                    SideEffect { tips.wanted = due }
                    val target = due?.let { tips.ready[it] }
                    // While a tip shows, a screen reader and a keyboard stay in it too.
                    Row(Modifier.fillMaxSize().focusProperties { onEnter = { if (target != null) cancelFocusChange() } }.focusGroup()
                        .then(if (target != null) Modifier.clearAndSetSemantics {} else Modifier)) {
                        if (expanded) NavigationRail(Modifier.statusBarsPadding().navigationBarsPadding(), containerColor = colors.ground) {
                            Spacer(Modifier.height(16.dp))
                            Page.entries.forEach { p -> NavigationRailItem(selected = page == p, onClick = { open(p) }, icon = { PageIcon(p) }, label = { Text(p.title) }) }
                        }
                        Scaffold(Modifier.weight(1f), containerColor = colors.ground, contentColor = colors.text, bottomBar = {
                            Column {
                                if (helper.running && page != Page.HOME) StopEverything(colors, Modifier.padding(horizontal = 16.dp), large = false) { helper.stop() }
                                if (!expanded) GoreeFloatingNavigationBar(
                                    destinations = Page.entries.map { p -> GoreeDestination(id = p.name, label = p.title, icon = { PageIcon(p) }) },
                                    selectedId = page.name,
                                    onDestinationSelected = { id -> open(Page.valueOf(id)) })
                            }
                        }) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                                key(page, readiness != null, helper.running, foregroundEpoch) {
                                    when (page) {
                                        Page.HOME -> if (helper.running) RunningContent(colors, helper.status) { helper.stop() }
                                            else HomePage(colors, helperSetup, state.mode == LabMode.ACTIVE, { helperOpen = true }, { open(Page.APPS) }) { lab.stop(); refresh() }
                                        Page.APPS -> PracticePage(colors, lab, state, ::refresh)
                                        Page.ACTIVITY -> ActivityPage(colors, state, ::practice) { lab.clearStoppedDemoHistory(); refresh() }
                                        Page.TOOLS -> {
                                            // The private check service connects a moment after the page opens.
                                            LaunchedEffect(inspection.state) { if (inspection.state != InspectionConnection.State.CONNECTING) own = inspection.inspect() }
                                            readiness?.let { WithoutComputerPage(colors, it, { readiness = null }) { readiness = null; helperOpen = true } }
                                                ?: ToolsPage(colors, own, helper.running, {
                                                    if (inspection.state == InspectionConnection.State.UNAVAILABLE) inspection.connect()
                                                    own = inspection.inspect()
                                                }) { readiness = ActivationEnvironment.inspect(context) }
                                        }
                                        Page.SETTINGS -> SettingsPage(colors, dark, { chosen ->
                                            preferences.edit { putBoolean(DARK, chosen) }
                                            dark = chosen
                                            AccessWidget.refresh(context)
                                        }, accent, { chosen ->
                                            preferences.edit { putString("accent_id", chosen.id) }
                                            accent = chosen
                                        }, screenPrivacy, changeScreenPrivacy, onSupport = { lab.stop(); refresh(); support = true },
                                            onGuide = { lab.stop(); refresh(); setupStep = 0; showSetup = true },
                                            widgetPlace = widgetPlace, onWidget = { AccessWidget.add(context) },
                                            onTips = { lab.stop(); refresh(); remember(emptySet()); open(Page.HOME) })
                                    }
                                }
                            }
                        }
                    }
                    if (due != null && target != null) TipOverlay(colors, due, target, { remember(seenTips + due) }) { remember(Tip.entries.toSet()) }
                } }
            }
        }
    }
}
