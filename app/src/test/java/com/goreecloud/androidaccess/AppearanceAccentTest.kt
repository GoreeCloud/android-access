package com.goreecloud.androidaccess

import com.goreecloud.ui.material3.GoreeAccent
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceAccentTest {
    @Test fun canonicalIdsRoundTrip() {
        assertEquals(setOf("iris", "lagoon", "ember", "moss"), GoreeAccent.entries.map { it.id }.toSet())
        GoreeAccent.entries.forEach { assertEquals(it, resolveAppearanceAccent(it.id)) }
    }

    @Test fun unknownAndMissingIdsUseMoss() {
        listOf(null, "", "MOSS", "neutral", "unknown", " moss ", "0").forEach {
            assertEquals(GoreeAccent.Moss, resolveAppearanceAccent(it))
        }
    }
}
