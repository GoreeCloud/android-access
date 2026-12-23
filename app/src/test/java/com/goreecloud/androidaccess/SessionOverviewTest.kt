package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class SessionOverviewTest {
    private val a = DemoClient.STORE
    private val b = DemoClient.DIAGNOSTICS
    private val cap = Capability.PACKAGE
    private val later = Grant(b, Capability.DEVICE, 6000L, false)
    private val sooner = Grant(a, cap, 2001L, true)
    private fun snapshot(grants: List<Grant> = listOf(later, sooner), now: Long = 1000L) =
        Snapshot(LabMode.ACTIVE, grants, emptyList(), null, now, true, null, null)

    @Test fun nearestExpiryFirstAndOneUseDistinguished() {
        assertEquals(listOf(SessionRow(a, cap, true, 2L), SessionRow(b, Capability.DEVICE, false, 5L)),
            visibleDemoSessions(snapshot()))
    }
    @Test fun expiredAndExactBoundaryNotDisplayed() {
        assertEquals(listOf(SessionRow(b, Capability.DEVICE, false, 4L)),
            visibleDemoSessions(snapshot(now = 2001L)))
        assertTrue(visibleDemoSessions(snapshot(now = 6000L)).isEmpty())
    }
    @Test fun invalidLifecycleSnapshotsFailClosed() {
        val s = snapshot()
        for (x in listOf(s.copy(foreground = false), s.copy(mode = LabMode.LOCKED),
            s.copy(mode = LabMode.STOPPED), s.copy(now = -1L))) {
            assertTrue(visibleDemoSessions(x).isEmpty())
        }
    }
    @Test fun stableTieOrderAndNoMutation() {
        val grants = listOf(Grant(b, cap, 2000L, false), Grant(a, cap, 2000L, true),
            Grant(a, Capability.DEVICE, 2000L, false))
        val s = snapshot(grants)
        val rows = visibleDemoSessions(s)
        assertEquals(listOf(a, a, b), rows.map { it.client })
        assertEquals(listOf(Capability.DEVICE, cap, cap), rows.map { it.capability })
        assertEquals(grants, s.grants)
    }
    @Test fun roundingSafeAtLongBoundary() {
        val s = snapshot(listOf(Grant(a, cap, Long.MAX_VALUE, false)), now = 0L)
        assertEquals(9223372036854776L, visibleDemoSessions(s).single().remainingSeconds)
    }
    @Test fun liveLabOneUseAndBackgroundDisappear() {
        val lab = PolicyLab { 1000L }; lab.enterForeground(); assertTrue(lab.reset()); assertTrue(lab.start())
        val review = lab.beginReview(a, cap)!!
        assertTrue(lab.approve(review.id, Duration.ONCE))
        assertEquals(1, visibleDemoSessions(lab.snapshot()).size)
        lab.read(a, cap)
        assertTrue(visibleDemoSessions(lab.snapshot()).isEmpty())
        assertTrue(lab.approve(lab.beginReview(b, cap)!!.id, Duration.FIVE))
        assertEquals(1, visibleDemoSessions(lab.snapshot()).size)
        lab.leaveForeground()
        assertTrue(visibleDemoSessions(lab.snapshot()).isEmpty())
    }
}
