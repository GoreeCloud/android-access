package com.goreecloud.androidaccess

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Filled
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.plug
import kotlin.math.roundToInt

/** Shown once each, at the real control, the first time it is there. */
internal enum class Tip(val title: String, val words: String) {
    CONNECT("Start here", "Your computer asks first, and you decide each time."),
    UNPLUG("You hold the plug", "Unplug ends access at once, even before the time is up."),
    WIDGET("See it at a glance", "The widget shows who has access, and can stop it.");

    companion object {
        const val SEEN = "tips_seen"

        /** Anything missing, unknown or of the wrong type counts as not seen. */
        fun restore(stored: Any?): Set<Tip> = entries.filter { it.name in (stored as? Set<*>).orEmpty() }.toSet()

        /** None while a computer has real access: nothing may cover how to stop it. */
        fun due(tip: Tip?, seen: Set<Tip>, realAccess: Boolean) = tip?.takeIf { it !in seen && !realAccess }
    }
}

/** Where the controls are that a tip can point at. */
internal class TipTargets {
    data class Target(val bounds: Rect, val said: String, val press: () -> Unit)
    val ready = mutableStateMapOf<Tip, Target>()
    var wanted by mutableStateOf<Tip?>(null)
}

internal val LocalTipTargets = staticCompositionLocalOf<TipTargets?> { null }

/** Marks the control for [tip]. Pressing it through the tip does what it always does. */
@Composable internal fun Modifier.tipTarget(tip: Tip, said: String, press: () -> Unit): Modifier {
    val targets = LocalTipTargets.current ?: return this
    val scroll = remember { BringIntoViewRequester() }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(targets.wanted) { if (targets.wanted == tip) scroll.bringIntoView() }
    val latest by rememberUpdatedState(press)
    val pressed = remember { { latest() } }  // Stays the same, so that an unchanged target is not a new one.
    // Observe layout bounds during composition, not inside SideEffect. A positioning callback
    // can be the only state change after the page first appears or finishes scrolling.
    val target = bounds?.let { TipTargets.Target(it, said, pressed) }
    SideEffect {
        if (target == null) targets.ready.remove(tip) else if (targets.ready[tip] != target) targets.ready[tip] = target
    }
    DisposableEffect(tip) { onDispose { targets.ready.remove(tip) } }
    return bringIntoViewRequester(scroll).onGloballyPositioned {
        // Only when all of it is on the screen.
        val seen = it.boundsInRoot()
        bounds = seen.takeIf { _ -> seen.height > it.size.height - 2 && seen.width > it.size.width - 2 }
    }
}

/** Space allocation in pixels, independent of Compose measurement.
 * The target, text and actions must never overlap at large font scales.
 */
internal data class TipBands(
    val actionsTop: Int, val wordsFrom: Int, val wordsTo: Int,
    val below: Boolean, val cableGap: Int, val highlight: Boolean,
) {
    companion object {
        fun large(top: Int, bottom: Int, ringTop: Int, ringBottom: Int,
                  actions: Int, margin: Int, cable: Int, minWords: Int): TipBands {
            val upperEnd = (ringTop - margin).coerceIn(top, bottom)
            val lowerStart = (ringBottom + margin).coerceIn(top, bottom)
            val candidates = listOfNotNull(
                if (bottom - lowerStart >= actions) {
                    val at = bottom - actions
                    val lowerEnd = (at - margin).coerceAtLeast(lowerStart)
                    if (upperEnd - top >= lowerEnd - lowerStart)
                        TipBands(at, top, upperEnd, false, 0, true)
                    else TipBands(at, lowerStart, lowerEnd, true, 0, true)
                } else null,
                if (upperEnd - top >= actions) {
                    val upperStart = (top + actions + margin).coerceAtMost(upperEnd)
                    if (upperEnd - upperStart >= bottom - lowerStart)
                        TipBands(top, upperStart, upperEnd, false, 0, true)
                    else TipBands(top, lowerStart, bottom, true, 0, true)
                } else null,
            )
            // Prefer the conventional bottom actions whenever the copy fits.
            val best = candidates.firstOrNull { it.wordsTo - it.wordsFrom >= minWords + cable }
                ?: candidates.maxByOrNull { it.wordsTo - it.wordsFrom }
            if (best == null || best.wordsTo - best.wordsFrom < minWords) {
                // On a very short viewport, keep the help scrollable and dismissible.
                // Omit the spotlight rather than cover the target with another control.
                val at = (bottom - actions).coerceAtLeast(top)
                return TipBands(at, top, (at - margin).coerceAtLeast(top), false, 0, false)
            }
            return best.copy(cableGap = if (best.wordsTo - best.wordsFrom >= minWords + cable) cable else 0)
        }
    }
}

/** The app's own cable plugs into the real control, and the rest of the screen fades. */
@Composable internal fun TipOverlay(colors: HelperColors, tip: Tip, target: TipTargets.Target, onDone: () -> Unit, onNever: () -> Unit) {
    BackHandler { onDone() }
    val slide = remember(tip) { Animatable(28f) }
    LaunchedEffect(tip) { slide.animateTo(0f, tween(500)) }
    val large = largeWords
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.getTop(density)
    val bottom = WindowInsets.navigationBars.getBottom(density)
    var actionsTop by remember { mutableIntStateOf(0) }
    var largeBands by remember(tip) { mutableStateOf<TipBands?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = "Tip"; isTraversalGroup = true }
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }) {
        val dp = density.density
        val width = constraints.maxWidth.toFloat(); val height = constraints.maxHeight.toFloat()
        val ring = target.bounds.let {
            when (tip) {
                Tip.CONNECT -> Rect(it.left - 8 * dp, it.top - 8 * dp, it.right + 8 * dp, it.bottom + 8 * dp)
                Tip.UNPLUG -> Rect(it.left, it.top - 4 * dp, it.right + 8 * dp, it.bottom + 4 * dp)
                Tip.WIDGET -> Rect(it.left - 18 * dp, it.top - 2 * dp, it.right + 18 * dp, it.bottom + 2 * dp)
            }
        }
        val fromRight = ring.width < width / 2 && ring.center.x > width / 2
        val lane = if (fromRight) ring.center.x else target.bounds.left + 48 * dp
        // The words go where there is more room. The buttons need their share below.
        val below = if (large) largeBands?.below ?: false else height - ring.bottom - bottom - 92 * dp >= ring.top - top
        val edge = if (below) ring.bottom + 4 * dp else ring.top - 4 * dp
        Canvas(Modifier.fillMaxSize()) {
            if (large && largeBands?.highlight == false) {
                drawRect(colors.ground)
                return@Canvas
            }
            // Unplug belongs to a line, and the line says what it unplugs.
            val hole = if (tip == Tip.UNPLUG && !large) Rect(16 * dp, ring.center.y - 38 * dp, width - 16 * dp, ring.center.y + 38 * dp) else ring
            drawPath(Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(RoundRect(hole, CornerRadius(hole.height / 2)))
            }, colors.ground.copy(alpha = .92f))
            if (below) drawRect(colors.ground, Offset(0f, edge), Size(width, height - edge)) else drawRect(colors.ground, Offset.Zero, Size(width, edge))
            if (!large || (largeBands?.cableGap ?: 0) > 0) withTransform({ translate(top = edge); scale(1f, if (below) 1f else -1f, Offset.Zero) }) {
                val room = if (below) (actionsTop - edge) / dp - 12 else (edge - top) / dp
                // The large-text band reserves 104dp; the cable ends at 92dp (+ stroke).
                val bend = if (large) 20f else (if (fromRight) 66f else 84f).coerceAtMost(room - 72).coerceAtLeast(20f)
                val straight = if (large) 0f else (if (fromRight) 50f else 96f).coerceAtMost(room - 72 - bend).coerceAtLeast(0f)
                val turn = (72 + straight) * dp; val end = turn + bend * dp
                val out = if (fromRight) width + 12 * dp else -12 * dp
                drawPath(Path().apply {
                    moveTo(lane, 60 * dp); lineTo(lane, turn)
                    cubicTo(lane, turn + bend * .86f * dp, lane + (out - lane) * .38f, end, out, end)
                }, colors.cable, style = Stroke(10 * dp, cap = StrokeCap.Round))
                plug(colors.cable, lane, slide.value * dp)
            }
            drawRoundRect(colors.cable, ring.topLeft, ring.size, CornerRadius(ring.height / 2), style = Stroke(4 * dp))
        }
        if (!large || largeBands?.highlight != false) Box(Modifier.offset { IntOffset(ring.left.roundToInt(), ring.top.roundToInt()) }.size((ring.width / dp).dp, (ring.height / dp).dp)
            .clip(RoundedCornerShape(50)).semantics { contentDescription = target.said; traversalIndex = -1f }
            .clickable(role = Role.Button, onClickLabel = null) { onDone(); target.press() })
        Layout({
            Column(Modifier.semantics { traversalIndex = -2f }.verticalScroll(rememberScrollState())) {
                if (!large) Text("Tip", color = colors.mint, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                Text(tip.title, Modifier.padding(top = 4.dp).semantics { heading() }, color = colors.text, fontSize = if (large) 26.sp else 32.sp,
                    lineHeight = if (large) 30.sp else 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                Text(tip.words, Modifier.padding(top = if (large) 6.dp else 10.dp), color = colors.soft, fontSize = if (large) 16.sp else 18.sp,
                    lineHeight = if (large) 22.sp else 27.sp)
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onNever, Modifier.weight(1f).fillMaxHeight().heightIn(min = 64.dp)) {
                    Text("No more tips", color = colors.mint, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
                Filled(colors, "Got it", onDone)
            }
        }, Modifier.fillMaxSize()) { parts, all ->
            val side = 24.dp.roundToPx()
            val row = (minOf(all.maxWidth, 440.dp.roundToPx()) - 2 * side).coerceAtLeast(1)
            val actions = parts[1].measure(Constraints.fixedWidth(row))
            if (large) {
                val margin = 12.dp.roundToPx()
                val safeTop = top + margin
                val safeBottom = (all.maxHeight - bottom - margin).coerceAtLeast(safeTop)
                val bands = TipBands.large(safeTop, safeBottom, ring.top.roundToInt(), ring.bottom.roundToInt(),
                    actions.height, margin, 104.dp.roundToPx(), 64.dp.roundToPx())
                val words = parts[0].measure(Constraints(maxWidth = row,
                    maxHeight = (bands.wordsTo - bands.wordsFrom - bands.cableGap).coerceAtLeast(1)))
                layout(all.maxWidth, all.maxHeight) {
                    largeBands = bands
                    val wordsAt = if (bands.below || !bands.highlight) bands.wordsFrom + bands.cableGap
                        else bands.wordsTo - bands.cableGap - words.height
                    words.place((all.maxWidth - row) / 2, wordsAt)
                    actions.place((all.maxWidth - row) / 2, bands.actionsTop)
                }
            } else {
                val actionsAt = all.maxHeight - bottom - 12.dp.roundToPx() - actions.height
                val left = if (fromRight) side else (lane + 48 * dp).roundToInt()
                val room = when {
                    fromRight -> (lane - 34 * dp).roundToInt() - side
                    else -> all.maxWidth - left - side
                }.coerceAtMost(row)
                val from = if (below) edge.roundToInt() else top + 8.dp.roundToPx()
                val to = if (below) actionsAt - 12.dp.roundToPx() else edge.roundToInt()
                val least = 20.dp.roundToPx()
                val words = parts[0].measure(Constraints(maxWidth = room.coerceAtLeast(1), maxHeight = (to - from - least).coerceAtLeast(1)))
                val gap = 64.dp.roundToPx().coerceAtMost(to - from - words.height).coerceAtLeast(least)
                layout(all.maxWidth, all.maxHeight) {
                    actionsTop = actionsAt
                    words.place(left, if (below) from + gap else to - gap - words.height)
                    actions.place((all.maxWidth - row) / 2, actionsAt)
                }
            }
        }
    }
}
