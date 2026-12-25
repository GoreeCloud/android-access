package com.goreecloud.androidaccess.helper

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The icon's own colors: deep green, mint and the amber cable. The whole app uses them. */
internal class HelperColors(
    val ground: Color, val text: Color, val soft: Color, val track: Color,
    val mint: Color, val onMint: Color, val mintTrack: Color,
    val cable: Color, val onCable: Color, val cableText: Color,
    val stop: Color, val onStop: Color, val struck: Color,
) {
    /** The same colors with the person's own accent in place of the icon's green. */
    fun with(accent: Color, onAccent: Color) = HelperColors(ground, text, soft, track, accent, onAccent, lerp(accent, onAccent, .35f),
        cable, onCable, cableText, stop, onStop, struck)

    companion object {
        val Dark = HelperColors(Color(0xFF152724), Color(0xFFF1F7F4), Color(0xFFB9CCC5), Color(0xFF34504A),
            Color(0xFFA7DEC6), Color(0xFF14261F), Color(0xFF74B399), Color(0xFFF0B75E), Color(0xFF2B1B00), Color(0xFFF0B75E),
            Color(0xFFFFB4AB), Color(0xFF4F1410), Color(0xFF84A097))
        val Light = HelperColors(Color(0xFFEEF6F2), Color(0xFF10201C), Color(0xFF46605A), Color(0xFFBFD5CD),
            Color(0xFF1F6A55), Color(0xFFFFFFFF), Color(0xFF4F9681), Color(0xFFE39B2A), Color(0xFF2B1B00), Color(0xFF855200),
            Color(0xFFB3261E), Color(0xFFFFFFFF), Color(0xFF6F8C83))

        // The drawn computer keeps a dark screen in both appearances.
        val Screen = Color(0xFF0C1715)
        val ScreenText = Color(0xFFF1F7F4)
        val ScreenSoft = Color(0xFFB9CCC5)
        val ScreenCode = Color(0xFFF0B75E)
        val ScreenError = Color(0xFFFFB4AB)
    }
}

private const val COMMAND = "ucli android-access start"
private val Lane = 48.dp
internal val Title = TextStyle(fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)

/** Large figures are sized to the space, not to the text setting: they are already huge. */
@Composable internal fun Dp.asFixedText() = with(LocalDensity.current) { toSp() }

// The cable, drawn the same way everywhere.

internal fun DrawScope.phone(color: Color, glyph: Color, check: Boolean) {
    drawRoundRect(color, Offset(0f, 0f), Size(96.dp.toPx(), 164.dp.toPx()), CornerRadius(24.dp.toPx()))
    val u = 1.dp.toPx()
    fun line(vararg p: Float) = drawPath(Path().apply {
        moveTo(p[0] * u, p[1] * u)
        for (i in 2 until p.size step 2) lineTo(p[i] * u, p[i + 1] * u)
    }, glyph, style = Stroke(10 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (check) line(26f, 84f, 41f, 100f, 70f, 67f) else {
        line(24f, 62f, 42f, 79f, 24f, 96f)
        line(50f, 100f, 70f, 100f)
    }
}

/** A plug pointing up, its tip at [tip]. */
internal fun DrawScope.plug(color: Color, x: Float, tip: Float) {
    drawRoundRect(color, Offset(x - 11.dp.toPx(), tip), Size(22.dp.toPx(), 28.dp.toPx()), CornerRadius(3.dp.toPx()))
    drawRoundRect(color, Offset(x - 22.dp.toPx(), tip + 22.dp.toPx()), Size(44.dp.toPx(), 38.dp.toPx()), CornerRadius(10.dp.toPx()))
}

private fun DrawScope.cable(color: Color, from: Float, to: Float = size.height, x: Float = Lane.toPx()) =
    drawLine(color, Offset(x, from), Offset(x, to), 10.dp.toPx())

/** True on a short phone, where drawings get smaller so the words and buttons still fit. */
internal val short: Boolean @Composable @ReadOnlyComposable get() = LocalConfiguration.current.screenHeightDp < 760

@Composable internal fun Wizard(colors: HelperColors, actions: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize(), color = colors.ground, contentColor = colors.text) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 16.dp), content = content)
            Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(24.dp, 12.dp, 24.dp, 20.dp).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp), content = actions)
        }
    }
}

@Composable internal fun RowScope.Filled(colors: HelperColors, label: String, onClick: () -> Unit) =
    Button(onClick, Modifier.weight(1f).fillMaxHeight().heightIn(min = 64.dp), shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.mint, contentColor = colors.onMint)) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }

@Composable internal fun RowScope.Outlined(colors: HelperColors, label: String, enabled: Boolean = true, onClick: () -> Unit) =
    OutlinedButton(onClick, Modifier.weight(1f).fillMaxHeight().heightIn(min = 64.dp), enabled = enabled, shape = RoundedCornerShape(32.dp),
        border = BorderStroke(2.dp, if (enabled) colors.mint else colors.track),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.mint, disabledContentColor = colors.soft)) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }

@Composable internal fun Heading(text: String, modifier: Modifier = Modifier, style: TextStyle = Title) =
    Text(text, modifier.semantics { heading() }, style = style)

/** The computer at the end of the cable. Its screen shows what the real one shows. */
@Composable private fun Computer(colors: HelperColors, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().drawBehind {
        val side = 14.dp.toPx()
        drawRoundRect(colors.mint, Offset(-side, size.height - 14.dp.toPx()), Size(size.width + 2 * side, 14.dp.toPx()), CornerRadius(7.dp.toPx()))
    }.padding(bottom = 16.dp).heightIn(min = if (short) 100.dp else 118.dp)
        .background(HelperColors.Screen, RoundedCornerShape(18.dp)).border(4.dp, colors.mint, RoundedCornerShape(18.dp))
        .padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable private fun Typed(text: String, color: Color = HelperColors.ScreenText) =
    Text(text, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp)

@Composable private fun Stop(colors: HelperColors, title: String, value: String, done: Boolean, onClick: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (short) 80.dp else 104.dp).drawBehind {
        cable(colors.cable, 0f)
        val middle = Offset(Lane.toPx(), center.y)
        drawCircle(colors.cable, 19.dp.toPx(), middle)
        if (!done) drawCircle(colors.ground, 15.dp.toPx(), middle) else {
            val u = 1.dp.toPx()
            drawPath(Path().apply {
                moveTo(middle.x - 8 * u, middle.y); lineTo(middle.x - 2 * u, middle.y + 6 * u); lineTo(middle.x + 9 * u, middle.y - 6 * u)
            }, colors.onCable, style = Stroke(3.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }.then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
        .padding(start = 96.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
        Text(value, Modifier.padding(start = 12.dp), color = if (done) colors.mint else colors.cableText, fontSize = 16.sp, lineHeight = 24.sp)
    }
}

@Composable internal fun ConnectScreen(colors: HelperColors, setup: HelperSetup, onSettings: () -> Unit, onCode: () -> Unit, onClose: () -> Unit) {
    val gap by animateDpAsState(if (setup.cable) (-10).dp else 22.dp, tween(380), label = "plug")
    Wizard(colors, {
        Outlined(colors, "Not now", onClick = onClose)
        when {
            setup.ready -> Filled(colors, "Get my code", onCode)
            setup.debugging != false -> Outlined(colors, "Plug it in", enabled = false) {}
            else -> Filled(colors, "Open Settings", onSettings)
        }
    }) {
        Box(Modifier.fillMaxWidth().heightIn(min = if (short) 232.dp else 256.dp).drawBehind {
            cable(colors.track, 164.dp.toPx())
            val tip = (164.dp + gap).toPx()
            cable(colors.cable, tip + 40.dp.toPx())
            plug(colors.cable, Lane.toPx(), tip)
            phone(colors.mint, colors.onMint, check = false)
        }) {
            Column(Modifier.padding(start = 120.dp, top = 28.dp)) {
                Text("Step 1 of 3", color = colors.mint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Heading("Connect your computer", Modifier.padding(top = 6.dp), Title.copy(fontSize = 32.sp, lineHeight = 36.sp))
            }
        }
        Stop(colors, "USB debugging", when (setup.debugging) { true -> "On"; false -> "Turn on"; null -> "Check it" }, setup.debugging == true, if (setup.debugging == true) null else onSettings)
        Stop(colors, "USB cable", if (setup.cable) "Connected" else "Plug it in", setup.cable, null)
        Box(Modifier.fillMaxWidth().height(if (short) 8.dp else 20.dp).drawBehind { cable(colors.cable, 0f) })
        Computer(colors) {
            Text("Then run this on the computer", color = HelperColors.ScreenSoft, fontSize = 14.sp, lineHeight = 20.sp)
            Typed(COMMAND)
        }
    }
}

/** The phone itself, filled with the code. */
@Composable private fun CodePanel(color: Color, content: @Composable ColumnScope.(Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val inner = maxWidth - 56.dp
        Column(Modifier.fillMaxWidth().background(color, RoundedCornerShape(44.dp)).padding(28.dp, 28.dp, 28.dp, 32.dp)) {
            // Four wide characters fill the width.
            content((inner / 4) / 0.63f)
        }
    }
}

@Composable private fun CodeText(code: String, size: Dp, color: Color, strike: Color?) {
    val text = size.coerceAtMost(if (short) 76.dp else 100.dp).asFixedText()
    val spoken = if (strike == null) "Code " + code.toList().joinToString(" ") else "The code no longer works"
    Column(Modifier.padding(top = 16.dp, bottom = 12.dp).clearAndSetSemantics { contentDescription = spoken }) {
        code.chunked(HelperGate.CODE_LENGTH / 2).forEach { part ->
            Text(part, Modifier.drawWithContent {
                drawContent()
                if (strike != null) drawLine(strike, Offset(-6.dp.toPx(), center.y), Offset(text.toPx() * 2.5f, center.y), 10.dp.toPx(), StrokeCap.Round)
            }, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = text, lineHeight = text, maxLines = 1, softWrap = false)
        }
    }
}

@Composable internal fun CodeScreen(colors: HelperColors, code: String, status: HelperStatus, onNew: () -> Unit, onCancel: () -> Unit) {
    val flow by rememberInfiniteTransition(label = "cable").animateFloat(0f, 1f,
        infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "waiting")
    Wizard(colors, {
        Outlined(colors, "Cancel", onClick = onCancel)
        Outlined(colors, "New code", onClick = onNew)
    }) {
        CodePanel(colors.mint) { size ->
            Text("Step 2 of 3", color = colors.onMint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("Type this on the computer", Modifier.padding(top = 4.dp).semantics { heading() },
                color = colors.onMint, fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
            CodeText(code, size, colors.onMint, null)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Canvas(Modifier.weight(1f).height(8.dp)) {
                    drawRoundRect(colors.mintTrack, cornerRadius = CornerRadius(4.dp.toPx()))
                    val part = status.leftMillis.toFloat() / status.lifetimeMillis.coerceAtLeast(1)
                    drawRoundRect(colors.onMint, size = Size(this.size.width * part.coerceIn(0f, 1f), this.size.height), cornerRadius = CornerRadius(4.dp.toPx()))
                }
                Text(HelperWords.clock(status.leftMillis), color = colors.onMint, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"))
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = if (short) 76.dp else 92.dp).drawBehind {
            cable(colors.cable, 40.dp.toPx())
            val dash = 12.dp.toPx()
            drawLine(colors.onCable, Offset(Lane.toPx(), 56.dp.toPx()), Offset(Lane.toPx(), size.height), 4.dp.toPx(), StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 10.dp.toPx()), -flow * dash))
            plug(colors.cable, Lane.toPx(), -10.dp.toPx())
        }.padding(start = 96.dp), contentAlignment = Alignment.CenterStart) {
            Text("One try. Don't share it.", color = colors.soft, fontSize = 16.sp, lineHeight = 24.sp)
        }
        Computer(colors) {
            Typed(COMMAND, HelperColors.ScreenSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Typed("Phone code:")
                Typed("_", HelperColors.ScreenCode)
            }
        }
    }
}

@Composable private fun Readable(@DrawableRes icon: Int, text: String, colors: HelperColors) =
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Icon(painterResource(icon), null, Modifier.size(32.dp), tint = colors.mint)
        Text(text, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
    }

@Composable private fun RowScope.Blocked(@DrawableRes icon: Int, text: String, colors: HelperColors) =
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(icon), null, Modifier.size(38.dp).drawWithContent {
            drawContent()
            val from = Offset(size.width * .13f, size.height * .94f); val to = Offset(size.width * .87f, size.height * .06f)
            drawLine(colors.ground, from, to, 10.dp.toPx())
            drawLine(colors.stop, from, to, 3.5.dp.toPx(), StrokeCap.Round)
        }, tint = colors.soft)
        Text(text, color = colors.soft, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
    }

internal enum class HelperTime(val label: String, val millis: Long) {
    SHORT("10 minutes", 600_000), HOUR("1 hour", 3_600_000), LONG("4 hours", 14_400_000)
}

/** The plug slides along its cable to one of a few times. Each part of the cable is one choice. */
@Composable internal fun TimeChoice(colors: HelperColors, times: List<String>, chosen: Int, onTime: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp)) {
        val part = maxWidth / times.size
        val at by animateDpAsState(part * chosen + part / 2, tween(220), label = "time")
        Canvas(Modifier.fillMaxSize()) {
            val y = center.y; val thick = 10.dp.toPx()
            drawLine(colors.track, Offset(thick / 2, y), Offset(size.width - thick / 2, y), thick, StrokeCap.Round)
            times.indices.forEach { drawCircle(colors.soft, 3.dp.toPx(), Offset((part * it + part / 2).toPx(), y)) }
            val x = at.toPx()
            drawLine(colors.cable, Offset(thick / 2, y), Offset(x, y), thick, StrokeCap.Round)
            drawRoundRect(colors.cable, Offset(x + 14.dp.toPx(), y - 11.dp.toPx()), Size(26.dp.toPx(), 22.dp.toPx()), CornerRadius(3.dp.toPx()))
            drawRoundRect(colors.cable, Offset(x - 22.dp.toPx(), y - 20.dp.toPx()), Size(42.dp.toPx(), 40.dp.toPx()), CornerRadius(11.dp.toPx()))
        }
        Row(Modifier.fillMaxSize().selectableGroup()) {
            times.forEachIndexed { index, label ->
                Box(Modifier.weight(1f).fillMaxHeight().selectable(index == chosen, role = Role.RadioButton) { onTime(index) }
                    .semantics { contentDescription = label })
            }
        }
    }
}

@Composable internal fun ConsentScreen(colors: HelperColors, time: HelperTime, onTime: (HelperTime) -> Unit, onAllow: () -> Unit, onDeny: () -> Unit) {
    Wizard(colors, {
        Outlined(colors, "Don't allow", onClick = onDeny)
        Filled(colors, "Allow", onAllow)
    }) {
        Text("Step 3 of 3", Modifier.padding(top = if (short) 4.dp else 20.dp), color = colors.mint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Heading("Let your computer read three things?", Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite })
        Column(Modifier.padding(top = if (short) 20.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Readable(com.goreecloud.androidaccess.R.drawable.ic_helper_phone, "Android version", colors)
            Readable(com.goreecloud.androidaccess.R.drawable.ic_helper_user, "Active phone user", colors)
            Readable(com.goreecloud.androidaccess.R.drawable.ic_helper_key, "Its own access level", colors)
        }
        Text("It can't touch", Modifier.padding(top = if (short) 20.dp else 32.dp, bottom = 14.dp), color = colors.soft, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        listOf(com.goreecloud.androidaccess.R.drawable.ic_blocked_settings to "Settings", com.goreecloud.androidaccess.R.drawable.ic_blocked_apps to "Apps",
            com.goreecloud.androidaccess.R.drawable.ic_blocked_files to "Files", com.goreecloud.androidaccess.R.drawable.ic_blocked_messages to "Messages")
            .chunked(if (com.goreecloud.androidaccess.largeWords) 2 else 4).forEachIndexed { line, pictures ->
                Row(Modifier.fillMaxWidth().padding(top = if (line == 0) 0.dp else 14.dp)) { pictures.forEach { (picture, name) -> Blocked(picture, name, colors) } }
            }
        Row(Modifier.fillMaxWidth().padding(top = if (short) 20.dp else 32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Stops by itself after", Modifier.weight(1f), color = colors.soft, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(time.label, color = colors.cableText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        TimeChoice(colors, HelperTime.entries.map { it.label }, time.ordinal) { onTime(HelperTime.entries[it]) }
        Text("Unplugging or restarting the phone stops it too.", Modifier.padding(top = 12.dp, bottom = 8.dp),
            color = colors.soft, fontSize = 16.sp, lineHeight = 24.sp)
    }
}

@Composable internal fun StopEverything(colors: HelperColors, modifier: Modifier = Modifier, large: Boolean = true, onStop: () -> Unit) =
    Button(onStop, modifier.fillMaxWidth().heightIn(min = if (large) 84.dp else 56.dp), shape = RoundedCornerShape(42.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.stop, contentColor = colors.onStop)) {
        Box(Modifier.size(if (large) 24.dp else 18.dp).background(colors.onStop, RoundedCornerShape(5.dp)))
        Text("Stop everything", Modifier.padding(start = 14.dp), fontSize = if (large) 24.sp else 18.sp, fontWeight = FontWeight.Bold)
    }

/** Takes the place of Home while the helper runs. */
@Composable internal fun RunningContent(colors: HelperColors, status: HelperStatus, onStop: () -> Unit) {
    // Large words do not fit inside the ring, so they go around it.
    val around = LocalDensity.current.fontScale > 1.3f
    Column(Modifier.widthIn(max = 440.dp).fillMaxSize()) {
    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp, 20.dp, 24.dp, 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (around) RunningTitle(colors)
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, if (around) 200.dp else if (short) 248.dp else 296.dp)
            Canvas(Modifier.size(side)) {
                val thick = 12.dp.toPx(); val inset = 14.dp.toPx(); val box = Size(size.width - 2 * inset, size.height - 2 * inset)
                val part = (status.leftMillis.toFloat() / status.lifetimeMillis.coerceAtLeast(1)).coerceIn(0f, 1f)
                drawArc(colors.track, 0f, 360f, false, Offset(inset, inset), box, style = Stroke(thick))
                drawArc(colors.cable, -90f, 360f * part, false, Offset(inset, inset), box, style = Stroke(thick))
                rotate(360f * part) {
                    drawRoundRect(colors.cable, Offset(center.x + 14.dp.toPx(), inset - 11.dp.toPx()), Size(24.dp.toPx(), 22.dp.toPx()), CornerRadius(3.dp.toPx()))
                    drawRoundRect(colors.cable, Offset(center.x - 22.dp.toPx(), inset - 20.dp.toPx()), Size(42.dp.toPx(), 40.dp.toPx()), CornerRadius(11.dp.toPx()))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!around) RunningTitle(colors)
                val clock = HelperWords.clock(status.leftMillis)
                Text(clock, Modifier.clearAndSetSemantics { contentDescription = "Stops in " + HelperWords.length(status.leftMillis) },
                    color = colors.text, fontSize = (side * if (clock.length > 5) .19f else .257f).asFixedText(), fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1)
                if (!around) RunningLimit(colors)
            }
        }
        if (around) RunningLimit(colors)
        Column(Modifier.padding(top = 24.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HelperOperation.entries.forEach { operation ->
                val answer = status.answers.find { it.operation == operation }
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                    Text(HelperWords.label(operation), Modifier.weight(1f), color = colors.soft, fontSize = 18.sp, lineHeight = 28.sp)
                    Text(answer?.let(HelperWords::value) ?: "Reading…", color = colors.text, fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    // Outside the scrolling part, so it is always in reach.
    StopEverything(colors, Modifier.padding(24.dp, 8.dp, 24.dp, 16.dp), onStop = onStop)
    }
}

@Composable private fun RunningTitle(colors: HelperColors) =
    Text("Helper running", Modifier.semantics { heading() }, color = colors.mint, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)

@Composable private fun RunningLimit(colors: HelperColors) = Text("Can only read", color = colors.soft, fontSize = 16.sp)

@Composable internal fun StoppedScreen(colors: HelperColors, end: HelperEnd, debugging: Boolean?, onSettings: () -> Unit, onAgain: () -> Unit, onDone: () -> Unit) {
    Wizard(colors, {
        Outlined(colors, "Start again", onClick = onAgain)
        Filled(colors, "Done", onDone)
    }) {
        val lift = if (short) 40.dp else 0.dp
        Box(Modifier.fillMaxWidth().height(400.dp - lift).drawBehind {
            phone(colors.mint, colors.onMint, check = true)
            translate(top = -lift.toPx()) {
            val u = 1.dp.toPx(); val w = size.width / 342f
            drawPath(Path().apply {
                moveTo(98f * w, 290 * u)
                cubicTo(136f * w, 372 * u, 212f * w, 390 * u, 238f * w, 334 * u)
                cubicTo(260f * w, 286 * u, 202f * w, 260 * u, 190f * w, 308 * u)
                cubicTo(176f * w, 370 * u, 276f * w, 400 * u, 380f * w, 352 * u)
            }, colors.cable, style = Stroke(10 * u, cap = StrokeCap.Round))
            rotate(-26f, Offset(84f * w, 262 * u)) { plug(colors.cable, 84f * w, 212 * u); cable(colors.cable, 264 * u, 292 * u, 84f * w) }
            }
        }) {
            Heading("Nothing is running", Modifier.padding(start = 120.dp, top = 44.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
        Text(HelperWords.summary(end), Modifier.padding(top = 12.dp), fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
        if (debugging != false) Row(Modifier.fillMaxWidth().padding(top = 28.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (debugging == true) "USB debugging is still on" else "USB debugging may still be on", Modifier.weight(1f), color = colors.soft, fontSize = 16.sp, lineHeight = 24.sp)
            TextButton(onSettings) {
                Text("Open Settings", color = colors.cableText, fontSize = 16.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
            }
        }
    }
}

@Composable internal fun RefusedScreen(colors: HelperColors, code: String, end: HelperEnd, onNew: () -> Unit, onCancel: () -> Unit) {
    val (title, detail) = HelperWords.refusal(end)
    Wizard(colors, {
        Outlined(colors, "Cancel", onClick = onCancel)
        Filled(colors, "New code", onNew)
    }) {
        CodePanel(colors.track) { size ->
            Heading(title, Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
            Text(detail, Modifier.padding(top = 6.dp), fontSize = 18.sp, lineHeight = 26.sp)
            CodeText(code, size, colors.struck, colors.stop)
        }
        Box(Modifier.fillMaxWidth().heightIn(min = if (short) 76.dp else 92.dp).drawBehind {
            cable(colors.cable, 64.dp.toPx())
            plug(colors.cable, Lane.toPx(), 22.dp.toPx())
        }.padding(start = 96.dp), contentAlignment = Alignment.CenterStart) {
            Text("Not you? Unplug the phone.", color = colors.soft, fontSize = 16.sp, lineHeight = 24.sp)
        }
        Computer(colors) {
            Typed(COMMAND, HelperColors.ScreenSoft)
            Typed("Refused. Nothing started.", HelperColors.ScreenError)
        }
    }
}
