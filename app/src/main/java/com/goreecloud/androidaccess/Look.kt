package com.goreecloud.androidaccess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Heading
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.phone
import com.goreecloud.androidaccess.helper.short

// Parts that every page shares. There are no boxes around things: words, one line per fact, and one amber cable.
// A solid cable is real access. A dotted cable is practice.

/** True when the person asked Android for much larger words. Then things go below each other instead of side by side. */
internal val largeWords: Boolean @Composable @ReadOnlyComposable get() = LocalDensity.current.fontScale > 1.3f

/** One page above the bottom bar. Its [actions] stay in reach while the rest scrolls. */
@Composable internal fun AppPage(actions: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp), content = content)
        if (actions != null) Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(24.dp, 8.dp, 24.dp, 12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp), content = actions)
    }
}

/** A drawing in the measures of the approved design, 342 wide. It shrinks on a short phone, so cables run on past its edge. */
@Composable internal fun Art(height: Int, modifier: Modifier = Modifier, draw: DrawScope.(unit: Float) -> Unit) {
    Canvas(modifier.fillMaxWidth(if (largeWords) .6f else if (short) .75f else 1f).aspectRatio(342f / height)) {
        val unit = 1.dp.toPx()
        scale(size.width / (342 * unit), Offset.Zero) { draw(unit) }
    }
}

/** Draws path data given in dp. */
internal fun DrawScope.line(data: String, color: Color, width: Float, dots: Boolean = false, join: StrokeJoin = StrokeJoin.Round) {
    val unit = 1.dp.toPx()
    scale(unit, Offset.Zero) {
        drawPath(PathParser().parsePathString(data).toPath(), color, style = Stroke(width, cap = StrokeCap.Round, join = join,
            pathEffect = if (dots) PathEffect.dashPathEffect(floatArrayOf(2f, 15f)) else null))
    }
}

internal fun DrawScope.filled(data: String, color: Color) = scale(1.dp.toPx(), Offset.Zero) {
    drawPath(PathParser().parsePathString(data).toPath(), color)
}

internal fun DrawScope.block(color: Color, x: Float, y: Float, width: Float, height: Float, corner: Float, line: Float = 0f) {
    val unit = 1.dp.toPx()
    drawRoundRect(color, Offset(x * unit, y * unit), Size(width * unit, height * unit), CornerRadius(corner * unit),
        style = if (line > 0f) Stroke(line * unit) else androidx.compose.ui.graphics.drawscope.Fill)
}

/** A made-up app. Its outline is always broken, so it never looks like a real one. */
internal fun DrawScope.madeUpApp(client: DemoClient, color: Color, x: Float, y: Float, side: Float) {
    val unit = 1.dp.toPx()
    translate(x * unit, y * unit) { scale(side / 40f, Offset.Zero) {
        drawRoundRect(color, Offset(2 * unit, 2 * unit), Size(36 * unit, 36 * unit), CornerRadius(11 * unit),
            style = Stroke(3 * unit, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * unit, 5.5f * unit))))
        line(if (client == DemoClient.STORE) "M12 16h16l-1.5 13h-13zM16 16v-3a4 4 0 0 1 8 0v3" else "M12 21l6 6 11-13", color, 3f)
    } }
}

/** The phone from the icon beside a title. */
@Composable internal fun PhoneTitle(colors: HelperColors, above: String, title: String) {
    Box(Modifier.fillMaxWidth().heightIn(min = 164.dp).drawBehind { phone(colors.mint, colors.onMint, check = false) }) {
        Column(Modifier.padding(start = 120.dp, top = 28.dp)) {
            Text(above, color = colors.mint, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            Heading(title, Modifier.padding(top = 6.dp))
        }
    }
}

@Composable internal fun Words(text: String, colors: HelperColors, modifier: Modifier = Modifier, large: Boolean = false) =
    Text(text, modifier, color = colors.soft, fontSize = if (large) 18.sp else 16.sp, lineHeight = if (large) 26.sp else 24.sp)

@Composable internal fun Section(text: String, colors: HelperColors, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, color = colors.mint, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)

/** The one thing to do on a page. */
@Composable internal fun MainButton(colors: HelperColors, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = if (short) 64.dp else 72.dp), enabled = enabled, shape = RoundedCornerShape(36.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.mint, contentColor = colors.onMint,
            disabledContainerColor = colors.track, disabledContentColor = colors.soft)) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }

@Composable internal fun SmallButton(label: String, color: Color, onClick: () -> Unit) =
    OutlinedButton(onClick, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), border = BorderStroke(2.dp, color),
        contentPadding = PaddingValues(horizontal = 20.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }

/** One fact on one line: a sign, what it is, and how it stands. */
@Composable internal fun Fact(colors: HelperColors, title: String, value: String = "", detail: String = "", height: Dp = 64.dp,
    valueColor: Color = colors.soft, onClick: (() -> Unit)? = null, after: (@Composable () -> Unit)? = null, sign: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (short) height * .84f else height)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else if (after == null) Modifier.semantics(mergeDescendants = true) {} else Modifier)
        .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        sign()
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
            if (value.isNotEmpty() && largeWords) Text(value, color = valueColor, fontSize = 16.sp, lineHeight = 24.sp)
            if (detail.isNotEmpty()) Text(detail, color = colors.soft, fontSize = 15.sp, lineHeight = 21.sp)
        }
        if (value.isNotEmpty() && !largeWords) Text(value, Modifier.widthIn(max = 190.dp), color = valueColor, fontSize = 16.sp, lineHeight = 24.sp,
            fontWeight = if (valueColor == colors.soft) FontWeight.Normal else FontWeight.Bold, textAlign = TextAlign.End)
        after?.invoke()
    }
}

/** Line drawings, 24 wide. */
internal object Signs {
    const val COMPUTER = "M4 4h16v11H4zM1.5 19h21"
    const val APPS = "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"
    const val PHONE = "M7 4.5a2.5 2.5 0 0 1 2.500-2.500h5a2.500 2.500 0 0 1 2.500 2.500v15a2.500 2.500 0 0 1-2.500 2.500h-5a2.500 2.500 0 0 1-2.500-2.500zM11 18.5h2"
    const val NEXT = "M9 5l7 7-7 7"
    const val OUT = "M8 5h11v11M19 5L6 18"
    const val BACK = "M15 5l-7 7 7 7"
    const val BUG = "M4 5h16v11H11l-5 4v-4H4zM12 8v3M12 13.5v.1"
    const val SHIELD = "M12 2.5l8 3v6c0 5-3.5 8.5-8 10-4.5-1.5-8-5-8-10v-6zM12 8v4M12 15.5v.1"
    const val SOURCE = "M8 7l-5 5 5 5M16 7l5 5-5 5M13.5 5l-3 14"
    const val PLUG = "M9 3v5M15 3v5M6 8h12v3a6 6 0 0 1-12 0zM12 17v4"
    const val FLAG = "M6 3v18M6 4h12l-3 4 3 4H6"
    const val NONE = "M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0-19 0M5.5 5.5l13 13"
    const val SEARCH = "M15.5 15.5L21 21M17 10a7 7 0 1 1-14 0a7 7 0 1 1 14 0"
    const val LOCK = "M5 13.5A2.5 2.5 0 0 1 7.5 11h9a2.5 2.5 0 0 1 2.500 2.500v5a2.5 2.5 0 0 1-2.500 2.500h-9A2.500 2.500 0 0 1 5 18.500zM8 11V7.5a4 4 0 0 1 8 0V11"
}

@Composable internal fun Sign(data: String, color: Color, size: Dp = 28.dp, weight: Float = 2f) = Canvas(Modifier.size(size)) {
    scale(this.size.width / 24.dp.toPx(), Offset.Zero) { line(data, color, weight) }
}

/** Fine. */
@Composable internal fun Good(colors: HelperColors) = Canvas(Modifier.size(28.dp)) {
    drawCircle(colors.mint)
    scale(size.width / 24.dp.toPx(), Offset.Zero) { line("M6.5 12.5l3.5 3.5 7-8", colors.onMint, 2.6f) }
}

/** Not there yet, or not known. */
@Composable internal fun Missing(colors: HelperColors) = Canvas(Modifier.size(28.dp)) {
    drawCircle(colors.soft, size.minDimension / 2 - 2.dp.toPx(), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))))
}

@Composable internal fun SwitchLine(colors: HelperColors, title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, Modifier.weight(1f), color = colors.text, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
        Box(Modifier.size(60.dp, 34.dp).background(if (on) colors.mint else colors.track, CircleShape).padding(horizontal = 5.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(24.dp).background(if (on) colors.onMint else colors.soft, CircleShape))
        }
    }
}

/** The dot of a choice. The line around it carries the choice itself. */
@Composable internal fun ChoiceDot(colors: HelperColors, on: Boolean) =
    Box(Modifier.size(28.dp).border(3.dp, if (on) colors.mint else colors.soft, CircleShape), contentAlignment = Alignment.Center) {
        if (on) Box(Modifier.size(12.dp).background(colors.mint, CircleShape))
    }
