package com.goreecloud.androidaccess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenPrivacyTest {
    private fun saved(choice: ScreenPrivacy) = ScreenPrivacy.restore(mapOf(
        ScreenPrivacy.MODE to choice.storedMode, ScreenPrivacy.HIDE_FROM_RECENTS to choice.hideFromRecents))

    @Test fun startsBlockedAndHidden() {
        val first = ScreenPrivacy.restore(emptyMap<String, Any>())
        assertTrue(first.blocked)
        assertFalse(first.recentsPicture)
    }

    @Test fun unreadableChoicesCountAsBlocked() {
        for (bad in listOf("", "always", "UNTIL_LEAVING", 1, true, null)) {
            assertTrue(ScreenPrivacy.restore(mapOf(ScreenPrivacy.MODE to bad)).blocked)
        }
        assertTrue(ScreenPrivacy.restore(mapOf(ScreenPrivacy.HIDE_FROM_RECENTS to "false")).hideFromRecents)
    }

    @Test fun onlyALastingChoiceIsRemembered() {
        assertEquals(ScreenshotMode.ALWAYS, saved(ScreenPrivacy(ScreenshotMode.ALWAYS)).mode)
        assertEquals(ScreenshotMode.BLOCK, saved(ScreenPrivacy(ScreenshotMode.UNTIL_LEAVING)).mode)
        assertEquals(ScreenshotMode.BLOCK, saved(ScreenPrivacy(ScreenshotMode.BLOCK)).mode)
        assertFalse(saved(ScreenPrivacy(ScreenshotMode.ALWAYS, hideFromRecents = false)).hideFromRecents)
    }

    @Test fun leavingEndsOnlyTheTemporaryChoice() {
        assertFalse(ScreenPrivacy(ScreenshotMode.UNTIL_LEAVING).blocked)
        assertTrue(ScreenPrivacy(ScreenshotMode.UNTIL_LEAVING).afterLeaving().blocked)
        assertFalse(ScreenPrivacy(ScreenshotMode.ALWAYS).afterLeaving().blocked)
        assertTrue(ScreenPrivacy(ScreenshotMode.BLOCK).afterLeaving().blocked)
    }

    @Test fun recentsPictureNeedsBothChoices() {
        for (mode in ScreenshotMode.entries) for (hide in listOf(true, false)) {
            assertEquals(mode == ScreenshotMode.ALWAYS && !hide, ScreenPrivacy(mode, hide).recentsPicture)
        }
    }
}
