package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class PolicyLabTest {
    private var time = 1000L
    private val lab = PolicyLab { time }.also { it.enterForeground(); check(it.reset()) }
    private val a = DemoClient.STORE
    private val b = DemoClient.DIAGNOSTICS
    private val cap = Capability.PACKAGE
    private fun grant(client: DemoClient, capability: Capability, duration: Duration): Boolean {
        val r = lab.beginReview(client, capability) ?: return false
        return lab.approve(r.id, duration)
    }
    @Test fun typedDenialsNeverContainPayload() {
        val cold = PolicyLab { time }
        assertEquals(DenialReason.BACKGROUND,(cold.read(a,cap) as DemoResult.Denied).reason)
        cold.enterForeground()
        assertEquals(DenialReason.LOCKED,(cold.read(a,cap) as DemoResult.Denied).reason)
        cold.reset()
        assertEquals(DenialReason.INACTIVE,(cold.read(a,cap) as DemoResult.Denied).reason)
        cold.start()
        assertEquals(DenialReason.NO_GRANT,(cold.read(a,cap) as DemoResult.Denied).reason)
    }
    @Test fun payloadIsScopeSpecificAndSynthetic() {
        lab.start(); grant(a,cap,Duration.ONCE)
        val result=lab.read(a,cap) as DemoResult.Allowed
        assertEquals(DemoPayload.Package("example.demo.package","1.0-demo"),result.payload)
        assertTrue(result.consumed)
        assertEquals(DenialReason.NO_GRANT,(lab.read(a,cap) as DemoResult.Denied).reason)
        grant(b,Capability.DEVICE,Duration.FIVE)
        val device=lab.read(b,Capability.DEVICE) as DemoResult.Allowed
        assertEquals(DemoPayload.Device("Fictional test device",36),device.payload)
        assertFalse(device.consumed)
    }
    @Test fun resultClearedOnPauseAndLockdown() {
        lab.start(); grant(a,cap,Duration.FIVE); lab.read(a,cap)
        assertNotNull(lab.snapshot().lastResult); lab.leaveForeground()
        assertNull(lab.snapshot().lastResult); lab.enterForeground(); lab.start()
        grant(a,cap,Duration.FIVE); lab.read(a,cap); lab.lockdown()
        assertNull(lab.snapshot().lastResult)
    }
    @Test fun resultClearedOnExpiryAndBulkRevoke() {
        lab.start(); grant(a,cap,Duration.FIVE); lab.read(a,cap); time += 300_000
        assertNull(lab.snapshot().lastResult)
        grant(a,cap,Duration.FIVE); lab.read(a,cap); lab.revokeAll()
        assertNull(lab.snapshot().lastResult)
    }
    @Test fun dismissResultDoesNotChangeGrant() {
        lab.start(); grant(a,cap,Duration.FIVE); lab.read(a,cap); lab.clearResult()
        assertNull(lab.snapshot().lastResult); assertEquals(1,lab.snapshot().grants.size)
    }
    @Test fun freshProcessRequiresRecovery() {
        val cold = PolicyLab { time }
        assertEquals(LockReason.COLD_START, cold.snapshot().lockReason)
        assertFalse(cold.reset()); cold.enterForeground()
        assertFalse(cold.start()); assertFalse(cold.request(a,cap))
        assertTrue(cold.reset()); assertEquals(LabMode.STOPPED,cold.snapshot().mode)
        assertTrue(cold.start()); assertFalse(cold.request(a,cap))
    }
    @Test fun restartNeverRestoresGrants() {
        lab.start(); grant(a,cap,Duration.FIVE); lab.lockdown()
        val cold = PolicyLab { time }; cold.enterForeground()
        assertEquals(LabMode.LOCKED,cold.snapshot().mode)
        assertTrue(cold.snapshot().grants.isEmpty()); assertNull(cold.snapshot().review)
        assertTrue(cold.reset()); assertTrue(cold.start()); assertFalse(cold.request(a,cap))
    }
    @Test fun revokeAllClearsPendingAndGrantsWithoutRestart() {
        lab.start(); grant(a,cap,Duration.FIVE); val r=lab.beginReview(b,cap)!!
        assertEquals(1,lab.revokeAll()); assertNull(lab.snapshot().review)
        assertFalse(lab.approve(r.id,Duration.ONCE)); assertFalse(lab.request(a,cap))
        assertEquals(LabMode.ACTIVE,lab.snapshot().mode)
    }
    @Test fun clockReasonOverridesColdStart() {
        val cold=PolicyLab { -1L }; cold.enterForeground()
        assertEquals(LockReason.CLOCK,cold.snapshot().lockReason); assertFalse(cold.reset())
    }
    @Test fun backgroundCannotStartOrApprove() {
        val fresh = PolicyLab { time }; assertFalse(fresh.start()); fresh.enterForeground(); assertTrue(fresh.reset()); assertTrue(fresh.start())
        val r = fresh.beginReview(a, cap)!!; fresh.leaveForeground()
        assertFalse(fresh.start()); assertFalse(fresh.approve(r.id, Duration.FIVE))
        fresh.enterForeground(); assertTrue(fresh.start()); assertFalse(fresh.approve(r.id, Duration.FIVE))
    }
    @Test fun pauseRevokesAllAndPreservesLockdown() {
        lab.start(); grant(a,cap,Duration.FIVE); lab.leaveForeground()
        assertTrue(lab.snapshot().grants.isEmpty()); assertEquals(LabMode.STOPPED,lab.snapshot().mode)
        lab.enterForeground(); lab.start(); lab.lockdown(); lab.leaveForeground()
        assertFalse(lab.reset()); lab.enterForeground(); assertEquals(LabMode.LOCKED,lab.snapshot().mode)
        assertTrue(lab.reset()); assertFalse(lab.request(a,cap))
    }
    @Test fun eventClassification() {
        lab.start(); lab.request(a,cap); grant(a,cap,Duration.ONCE); lab.request(a,cap); lab.leaveForeground()
        val kinds=lab.snapshot().events.map { it.kind }.toSet()
        assertTrue(kinds.containsAll(EventKind.entries))
    }
    @Test fun reviewExpiresAtBoundary() {
        lab.start(); val r=lab.beginReview(a, cap)!!; time += 60_000
        assertFalse(lab.approve(r.id, Duration.FIVE)); assertNull(lab.snapshot().review)
        assertFalse(lab.request(a, cap))
    }
    @Test fun reviewCannotReplay() {
        lab.start(); val r=lab.beginReview(a, cap)!!
        assertTrue(lab.approve(r.id, Duration.ONCE)); assertFalse(lab.approve(r.id, Duration.FIVE))
        assertTrue(lab.request(a, cap)); assertFalse(lab.request(a, cap))
    }
    @Test fun staleReviewCannotCrossRestart() {
        lab.start(); val r=lab.beginReview(a, cap)!!; lab.stop(); lab.start()
        val fresh=lab.beginReview(a, cap)!!; assertNotEquals(r.id, fresh.id)
        assertFalse(lab.approve(r.id, Duration.FIVE)); assertTrue(lab.approve(fresh.id, Duration.ONCE))
    }
    @Test fun cancelAndDenyInvalidateReview() {
        lab.start(); val first=lab.beginReview(a,cap)!!; lab.cancelReview(first.id)
        assertFalse(lab.approve(first.id,Duration.FIVE)); val second=lab.beginReview(a,cap)!!
        lab.denyReview(second.id); assertFalse(lab.approve(second.id,Duration.FIVE))
    }
    @Test fun lockdownInvalidatesReview() {
        lab.start(); val r=lab.beginReview(a,cap)!!; lab.lockdown()
        assertNull(lab.snapshot().review); assertFalse(lab.approve(r.id,Duration.FIVE))
    }
    @Test fun simultaneousReviewAndScopeRevocation() {
        lab.start(); val r=lab.beginReview(a,cap)!!
        assertNull(lab.beginReview(b,cap)); lab.revoke(a,cap); assertFalse(lab.approve(r.id,Duration.FIVE))
    }
    @Test fun defaultDeny() { assertFalse(lab.request(a, cap)); assertFalse(grant(a, cap, Duration.FIVE)) }
    @Test fun activeWithoutGrantDenied() { lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun oneUseIsConsumed() { lab.start(); assertTrue(grant(a, cap, Duration.ONCE)); assertTrue(lab.request(a, cap)); assertFalse(lab.request(a, cap)) }
    @Test fun clientAndScopeIsolation() { lab.start(); grant(a, cap, Duration.FIVE); assertFalse(lab.request(b, cap)); assertFalse(lab.request(a, Capability.DEVICE)); assertTrue(lab.request(a, cap)) }
    @Test fun exactExpiryBoundary() { lab.start(); grant(a, cap, Duration.FIVE); time += 299999; assertTrue(lab.request(a, cap)); time++; assertFalse(lab.request(a, cap)); assertTrue(lab.snapshot().grants.isEmpty()) }
    @Test fun stopRevokes() { lab.start(); grant(a, cap, Duration.FIVE); lab.stop(); lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun stoppingWhenNotRunningRecordsNothing() {
        val stopped = lab.snapshot(); lab.stop(); assertEquals(stopped, lab.snapshot())
        lab.lockdown(); val locked = lab.snapshot(); lab.stop(); assertEquals(locked, lab.snapshot())
        lab.reset(); lab.start(); lab.stop()
        assertEquals("Simulation stopped; all demo grants revoked", lab.snapshot().events.first().message)
    }
    @Test fun denyRevokes() { lab.start(); grant(a, cap, Duration.FIVE); lab.deny(a, cap); assertFalse(lab.request(a, cap)) }
    @Test fun revokeIsScoped() { lab.start(); grant(a, cap, Duration.FIVE); grant(b, cap, Duration.FIVE); lab.revoke(a, cap); assertFalse(lab.request(a, cap)); assertTrue(lab.request(b, cap)) }
    @Test fun lockdownIsLatched() { lab.start(); grant(a, cap, Duration.FIVE); lab.lockdown(); lab.stop(); assertFalse(lab.start()); assertFalse(grant(a, cap, Duration.FIVE)); assertFalse(lab.request(a, cap)); assertTrue(lab.reset()); assertEquals(LabMode.STOPPED, lab.snapshot().mode); lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun backwardsClockLocks() { lab.start(); grant(a, cap, Duration.FIVE); time--; assertFalse(lab.request(a, cap)); assertEquals(LabMode.LOCKED, lab.snapshot().mode); assertTrue(lab.snapshot().grants.isEmpty()) }
    @Test fun overflowClockLocks() { time=Long.MAX_VALUE; assertFalse(lab.start()); assertEquals(LabMode.LOCKED, lab.snapshot().mode) }
    @Test fun boundedEvents() { repeat(100) { lab.request(a, cap) }; assertEquals(50, lab.snapshot().events.size); assertEquals(101L, lab.snapshot().events.first().sequence) }
    @Test fun stoppedHistoryClearLeavesMarkerAndMonotonicSequence() {
        lab.start(); lab.request(a, cap); lab.stop()
        val before = lab.snapshot()
        assertTrue(lab.clearStoppedDemoHistory())
        val after = lab.snapshot()
        assertEquals(1, after.events.size)
        assertEquals(before.events.first().sequence + 1, after.events.single().sequence)
        assertEquals(EventKind.LIFECYCLE, after.events.single().kind)
        assertEquals("Demo history cleared (${before.events.size} prior events)", after.events.single().message)
        assertEquals(before.copy(events = after.events), after)
    }

    @Test fun activeHistoryCannotBeClearedEvenWithNoGrant() {
        lab.start()
        val before = lab.snapshot()
        assertFalse(lab.clearStoppedDemoHistory())
        assertEquals(before, lab.snapshot())
        grant(a, cap, Duration.FIVE)
        lab.beginReview(b, cap)
        val active = lab.snapshot()
        assertFalse(lab.clearStoppedDemoHistory())
        assertEquals(active, lab.snapshot())
    }

    @Test fun lockedAndBackgroundHistoryCannotBeCleared() {
        lab.lockdown()
        val locked = lab.snapshot()
        assertFalse(lab.clearStoppedDemoHistory())
        assertEquals(locked, lab.snapshot())
        assertTrue(lab.reset())
        lab.leaveForeground()
        val background = lab.snapshot()
        assertFalse(lab.clearStoppedDemoHistory())
        assertEquals(background, lab.snapshot())
    }

    @Test fun clearingCannotBypassClockFailureOrColdStart() {
        val cold = PolicyLab { time }; cold.enterForeground()
        assertFalse(cold.clearStoppedDemoHistory())
        assertEquals(LockReason.COLD_START, cold.snapshot().lockReason)
        time--
        assertFalse(lab.clearStoppedDemoHistory())
        assertEquals(LockReason.CLOCK, lab.snapshot().lockReason)
        assertTrue(lab.snapshot().events.any { it.kind == EventKind.SECURITY })
    }

    @Test fun concurrentOneShot() { lab.start(); grant(a, cap, Duration.ONCE); val pool=java.util.concurrent.Executors.newFixedThreadPool(4); try { val results=(1..32).map { pool.submit<Boolean> { lab.request(a, cap) } }; assertEquals(1, results.count { it.get() }) } finally { pool.shutdownNow() } }
}
