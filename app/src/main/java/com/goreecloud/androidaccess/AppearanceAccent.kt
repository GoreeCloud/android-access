package com.goreecloud.androidaccess

import com.goreecloud.ui.material3.GoreeAccent

/** Persist canonical IDs rather than enum ordinals or localized display labels. */
internal fun resolveAppearanceAccent(stored: String?): GoreeAccent =
    GoreeAccent.entries.firstOrNull { it.id == stored } ?: GoreeAccent.Moss
