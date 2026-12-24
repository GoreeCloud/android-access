package com.goreecloud.androidaccess

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Filled
import com.goreecloud.androidaccess.helper.Heading
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.Outlined
import com.goreecloud.androidaccess.helper.Wizard

internal const val SETUP_STEPS = 3

/** One cable runs through all three steps: solid while it is about real access, dotted for practice. */
@Composable internal fun SetupGuide(colors: HelperColors, step: Int, onStep: (Int) -> Unit, onDone: (practice: Boolean) -> Unit) {
    BackHandler(step > 0) { onStep(step - 1) }
    Wizard(colors, {
        when (step) {
            0 -> Filled(colors, "Continue") { onStep(1) }
            1 -> { Outlined(colors, "Back") { onStep(0) }; Filled(colors, "Continue") { onStep(2) } }
            else -> { Outlined(colors, "Skip") { onDone(false) }; Filled(colors, "Start practice") { onDone(true) } }
        }
    }) {
        Art(420) {
            when (step) {
                0 -> {
                    block(colors.mint, 83f, 0f, 176f, 270f, 40f)
                    line("M126 96l34 32-34 32M174 168h38", colors.onMint, 18f)
                    block(colors.cable, 153f, 268f, 36f, 40f, 5f); block(colors.cable, 137f, 300f, 68f, 58f, 15f)
                    line("M171 358c0 28 18 46 42 46h200", colors.cable, 14f)
                }
                1 -> {
                    line("M70 404h330", colors.cable, 14f, dots = true)
                    line("M-60 404h80c26 0 38-14 38-40V276", colors.cable, 14f)
                    block(HelperColors.Screen, 21f, 40f, 300f, 206f, 22f); block(colors.mint, 21f, 40f, 300f, 206f, 22f, line = 6f)
                    block(colors.mint, -8f, 256f, 358f, 20f, 10f)
                    val light = HelperColors.Dark.mint
                    fun glyph(x: Float, draw: () -> Unit) = translate(x.dp.toPx(), 88.dp.toPx()) { scale(1.55f, Offset.Zero) { draw() } }
                    glyph(58f) { block(light, 8f, 2f, 16f, 28f, 4.5f); line("M13.5 25h5", HelperColors.Screen, 2.5f) }
                    glyph(146f) { filled("M16 3a7 7 0 1 1 0 14a7 7 0 1 1 0-14zM3 29c0-7 6-10 13-10s13 3 13 10z", light) }
                    glyph(234f) {
                        filled("M11 12.5a8.5 8.5 0 1 1 0 17a8.5 8.5 0 1 1 0-17z", light); filled("M11 18a3 3 0 1 1 0 6a3 3 0 1 1 0-6z", HelperColors.Screen)
                        line("M17 15L28 4M23 9l4 4", light, 4.5f)
                    }
                    for (x in listOf(83f, 171f, 259f)) {
                        drawCircle(colors.cable, 16.dp.toPx(), Offset(x.dp.toPx(), 182.dp.toPx()))
                        line("M${x - 7} 183l5 5 9-11", colors.onCable, 3.5f)
                    }
                }
                else -> {
                    line("M-60 404h80c30 0 50-14 50-40V240", colors.cable, 14f, dots = true)
                    line("M272 236v60c0 24-16 36-40 36H92", colors.cable, 14f, dots = true)
                    madeUpApp(DemoClient.STORE, colors.cable, 0f, 66f, 140f)
                    madeUpApp(DemoClient.DIAGNOSTICS, colors.cable, 202f, 66f, 140f)
                }
            }
        }
        Text("Step ${step + 1} of $SETUP_STEPS", Modifier.padding(top = 24.dp), color = colors.mint, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
        Heading(when (step) {
            0 -> "Your access. Your\u00A0control."
            1 -> "You say yes. You pull the plug."
            else -> "Practice with made\u2011up apps"
        }, Modifier.padding(top = 6.dp))
        Words(when (step) {
            0 -> "See what can reach into your phone, and stop it. No account, no internet."
            1 -> "Your computer can read three things over USB. It asks first, and stops by itself."
            else -> "Say yes, say no, take it back. Nothing real is read or saved."
        }, colors, Modifier.padding(top = 14.dp), large = true)
    }
}
