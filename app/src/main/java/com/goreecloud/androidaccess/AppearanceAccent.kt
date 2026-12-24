package com.goreecloud.androidaccess

import androidx.compose.ui.graphics.Color
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.ui.material3.GeneratedGoreePalettes
import com.goreecloud.ui.material3.GoreeAccent

/** In the order that Settings shows them. The first is the app's own green. */
internal val appAccents = listOf(GoreeAccent.Moss, GoreeAccent.Lagoon, GoreeAccent.Iris, GoreeAccent.Ember)

/** Persist canonical IDs rather than enum ordinals or localized display labels. */
internal fun resolveAppearanceAccent(stored: String?): GoreeAccent = appAccents.firstOrNull { it.id == stored } ?: GoreeAccent.Moss

internal fun accentColor(accent: GoreeAccent, dark: Boolean, role: String = "brand") =
    Color(GeneratedGoreePalettes.palettes.getValue(accent.id + if (dark) "/dark" else "/light").getValue(role))

/** The icon's colors, or the same ones with a shared accent in place of the green. */
internal fun appColors(accent: GoreeAccent, dark: Boolean): HelperColors {
    val own = if (dark) HelperColors.Dark else HelperColors.Light
    return if (accent == GoreeAccent.Moss) own else own.with(accentColor(accent, dark), accentColor(accent, dark, "on-brand"))
}
