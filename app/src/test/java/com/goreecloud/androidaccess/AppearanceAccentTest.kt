package com.goreecloud.androidaccess

import com.goreecloud.ui.material3.GoreeAccent
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.math.pow
import org.junit.Test

class AppearanceAccentTest {
    @Test fun canonicalIdsRoundTrip() {
        assertEquals(setOf("iris", "lagoon", "ember", "moss"), appAccents.map { it.id }.toSet())
        appAccents.forEach { assertEquals(it, resolveAppearanceAccent(it.id)) }
    }

    @Test fun unknownAndMissingIdsUseMoss() {
        listOf(null, "", "MOSS", "neutral", "unknown", " moss ", "0").forEach {
            assertEquals(GoreeAccent.Moss, resolveAppearanceAccent(it))
        }
    }

    /** Words, buttons and the cable's label must stay readable in every color. */
    @Test fun everyColorIsReadable() {
        fun light(c: Color): Double = listOf(c.red to .2126, c.green to .7152, c.blue to .0722)
            .sumOf { (v, share) -> share * if (v <= .04045) v / 12.92 else ((v + .055) / 1.055).pow(2.4) }
        fun contrast(a: Color, b: Color) = (maxOf(light(a), light(b)) + .05) / (minOf(light(a), light(b)) + .05)
        for (accent in appAccents) for (dark in listOf(true, false)) with(appColors(accent, dark)) {
            for ((words, behind) in listOf(text to ground, soft to ground, mint to ground, cableText to ground, onMint to mint, onStop to stop, onCable to cable))
                assertTrue("$accent dark=$dark ${contrast(words, behind)}", contrast(words, behind) >= 4.5)
        }
    }
}
