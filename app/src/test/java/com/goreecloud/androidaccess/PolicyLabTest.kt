package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class PolicyLabTest {
    private var time = 1000L
    private val lab = PolicyLab { time }
    private val a = DemoClient.STORE
    private val b = DemoClient.DIAGNOSTICS
    private val cap = Capability.PACKAGE
    @Test fun defaultDeny() { assertFalse(lab.request(a, cap)); assertFalse(lab.grant(a, cap, Duration.FIVE)) }
    @Test fun activeWithoutGrantDenied() { lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun oneUseIsConsumed() { lab.start(); assertTrue(lab.grant(a, cap, Duration.ONCE)); assertTrue(lab.request(a, cap)); assertFalse(lab.request(a, cap)) }
    @Test fun clientAndScopeIsolation() { lab.start(); lab.grant(a, cap, Duration.FIVE); assertFalse(lab.request(b, cap)); assertFalse(lab.request(a, Capability.DEVICE)); assertTrue(lab.request(a, cap)) }
    @Test fun exactExpiryBoundary() { lab.start(); lab.grant(a, cap, Duration.FIVE); time += 299999; assertTrue(lab.request(a, cap)); time++; assertFalse(lab.request(a, cap)); assertTrue(lab.snapshot().grants.isEmpty()) }
    @Test fun stopRevokes() { lab.start(); lab.grant(a, cap, Duration.FIVE); lab.stop(); lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun denyRevokes() { lab.start(); lab.grant(a, cap, Duration.FIVE); lab.deny(a, cap); assertFalse(lab.request(a, cap)) }
    @Test fun revokeIsScoped() { lab.start(); lab.grant(a, cap, Duration.FIVE); lab.grant(b, cap, Duration.FIVE); lab.revoke(a, cap); assertFalse(lab.request(a, cap)); assertTrue(lab.request(b, cap)) }
    @Test fun lockdownIsLatched() { lab.start(); lab.grant(a, cap, Duration.FIVE); lab.lockdown(); lab.stop(); assertFalse(lab.start()); assertFalse(lab.grant(a, cap, Duration.FIVE)); assertFalse(lab.request(a, cap)); assertTrue(lab.reset()); assertEquals(LabMode.STOPPED, lab.snapshot().mode); lab.start(); assertFalse(lab.request(a, cap)) }
    @Test fun backwardsClockLocks() { lab.start(); lab.grant(a, cap, Duration.FIVE); time--; assertFalse(lab.request(a, cap)); assertEquals(LabMode.LOCKED, lab.snapshot().mode); assertTrue(lab.snapshot().grants.isEmpty()) }
    @Test fun overflowClockLocks() { time=Long.MAX_VALUE; assertFalse(lab.start()); assertEquals(LabMode.LOCKED, lab.snapshot().mode) }
    @Test fun boundedEvents() { repeat(100) { lab.request(a, cap) }; assertEquals(50, lab.snapshot().events.size); assertEquals(100L, lab.snapshot().events.first().sequence) }
    @Test fun concurrentOneShot() { lab.start(); lab.grant(a, cap, Duration.ONCE); val pool=java.util.concurrent.Executors.newFixedThreadPool(4); try { val results=(1..32).map { pool.submit<Boolean> { lab.request(a, cap) } }; assertEquals(1, results.count { it.get() }) } finally { pool.shutdownNow() } }
}
