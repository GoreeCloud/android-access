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

    @Test fun largeWidgetNearBottomMovesActionsAboveSpotlight() {
        val b = TipBands.large(32, 700, 520, 620, 90, 12, 104, 64)
        assertTrue(b.highlight)
        assertEquals(32, b.actionsTop)
        assertTrue(b.wordsFrom >= b.actionsTop + 90 + 12)
        assertTrue(b.wordsTo <= 520 - 12)
        assertEquals(104, b.cableGap)
    }

    @Test fun largeTopTargetKeepsActionsAtBottom() {
        val b = TipBands.large(32, 700, 80, 160, 90, 12, 104, 64)
        assertTrue(b.highlight && b.below)
        assertEquals(610, b.actionsTop)
        assertTrue(b.wordsFrom >= 160 + 12)
        assertTrue(b.wordsTo <= b.actionsTop - 12)
        assertEquals(104, b.cableGap)
    }

    @Test fun largeCompactScreenDropsCableBeforeDroppingSpotlight() {
        val b = TipBands.large(32, 380, 150, 240, 100, 12, 104, 64)
        assertTrue(b.highlight)
        assertEquals(0, b.cableGap)
        assertTrue(b.wordsTo - b.wordsFrom >= 64)
    }

    @Test fun largeShortScreenUsesDismissibleTextWithoutSpotlight() {
        val b = TipBands.large(32, 240, 105, 175, 100, 12, 104, 64)
        assertTrue(!b.highlight)
        assertEquals(0, b.cableGap)
        assertTrue(b.wordsTo <= b.actionsTop - 12)
    }

    @Test fun largeBandsRemainDisjointAcrossViewportAndTargetPositions() {
        for (bottom in 220..900 step 20) {
            for (ringTop in 32..(bottom - 32) step 16) {
                val ringBottom = minOf(bottom, ringTop + 64)
                for (actions in listOf(64, 90, 120)) {
                    val b = TipBands.large(32, bottom, ringTop, ringBottom, actions, 12, 104, 64)
                    assertTrue(b.actionsTop >= 32 && b.actionsTop + actions <= bottom)
                    assertTrue(b.wordsFrom >= 32 && b.wordsTo <= bottom && b.wordsFrom <= b.wordsTo)
                    assertTrue(b.wordsTo <= b.actionsTop || b.wordsFrom >= b.actionsTop + actions)
                    if (b.highlight) {
                        assertTrue(b.actionsTop + actions <= ringTop || b.actionsTop >= ringBottom)
                        assertTrue(b.wordsTo <= ringTop || b.wordsFrom >= ringBottom)
                        assertTrue(b.wordsTo - b.wordsFrom >= 64 + b.cableGap)
                    } else assertEquals(0, b.cableGap)
                }
            }
        }
    }
}
