package com.goreecloud.ui.material3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Consumer-specific opaque token checks. Not a rendered UI accessibility audit:
 * actual component states, alpha compositing, text scaling, focus and AT are
 * separately qualified. Never alter pinned upstream tokens to pass this test.
 */
class AndroidAccessAccentContrastTest {
    private fun luminance(color: Long): Double {
        assertEquals("Opaque role required", 0xFFL, (color ushr 24) and 0xFFL)
        fun linear(shift: Int): Double {
            val c = ((color ushr shift) and 0xFFL).toDouble() / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (max(x, y) + 0.05) / (min(x, y) + 0.05)
    }

    @Test fun referenceContrastValues() {
        assertEquals(21.0, contrast(0xFF000000L, 0xFFFFFFFFL), 1e-10)
        assertEquals(1.0, contrast(0xFF808080L, 0xFF808080L), 1e-10)
        assertEquals(contrast(0xFF000000L, 0xFF808080L),
            contrast(0xFF808080L, 0xFF000000L), 1e-10)
    }

    @Test fun supportedAccentNavigationAndContentRolePairs() {
        val pairs = listOf(
            Triple("text", "lens-solid", 4.5),
            Triple("text-soft", "lens-solid", 4.5),
            Triple("on-brand-container", "brand-container", 4.5),
            Triple("text-soft", "surface-tonal", 4.5),
            Triple("brand", "canvas", 4.5),
            Triple("brand", "surface", 4.5),
            Triple("focus-ring", "lens-solid", 3.0),
            Triple("focus-ring", "surface", 3.0),
            Triple("outline", "surface", 3.0)
        )
        for (accent in GoreeAccent.entries) for (appearance in listOf("light", "dark")) {
            val colors = GeneratedGoreePalettes.palettes.getValue("${accent.id}/$appearance")
            for ((fg, bg, threshold) in pairs) {
                val measured = contrast(colors.getValue(fg), colors.getValue(bg))
                assertTrue("${accent.id}/$appearance: $fg on $bg = $measured < $threshold",
                    measured >= threshold)
            }
        }
    }
}
