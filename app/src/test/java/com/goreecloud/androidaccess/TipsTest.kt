package com.goreecloud.androidaccess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TipsTest {
    @Test fun whatWasSeenIsRemembered() {
        assertEquals(setOf(Tip.UNPLUG), Tip.restore(setOf("UNPLUG")))
        assertEquals(Tip.entries.toSet(), Tip.restore(Tip.entries.map { it.name }.toSet()))
    }

    @Test fun anythingUnreadableCountsAsNotSeen() {
        for (stored in listOf(null, true, "UNPLUG", setOf(7, "OLD_TIP"), emptySet<String>())) assertEquals(emptySet<Tip>(), Tip.restore(stored))
    }

    @Test fun eachTipShowsOnce() {
        assertEquals(Tip.CONNECT, Tip.due(Tip.CONNECT, emptySet(), realAccess = false))
        assertNull(Tip.due(Tip.CONNECT, setOf(Tip.CONNECT), realAccess = false))
        assertNull(Tip.due(null, emptySet(), realAccess = false))
    }

    @Test fun noTipCoversRealAccess() {
        for (tip in Tip.entries) assertNull(Tip.due(tip, emptySet(), realAccess = true))
    }

    @Test fun tipsStayShort() {
        for (tip in Tip.entries) assertTrue(tip.name, tip.title.length <= 20 && tip.words.length <= 60)
    }
}
