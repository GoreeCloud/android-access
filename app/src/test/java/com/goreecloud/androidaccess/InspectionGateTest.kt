package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class InspectionGateTest {
    private var reads = 0
    private val fixture = SelfDiagnostics.Available("demo",9,36,37,30,1,true)
    private val gate = InspectionGate { reads++; fixture }
    @Test fun denyWithoutLease() {
        assertSame(SelfDiagnostics.Unavailable,gate.read(null,true))
        assertEquals(0,reads)
    }
    @Test fun denyOtherProcessEvenWithValidLease() {
        assertNull(gate.open(false))
        val token=gate.open(true)
        assertSame(SelfDiagnostics.Unavailable,gate.read(token,false))
        assertEquals(0,reads)
    }
    @Test fun currentLeaseReadsOnlyOwnMetadata() {
        assertEquals(fixture,gate.read(gate.open(true),true))
        assertEquals(1,reads)
    }
    @Test fun replacementInvalidatesEarlierLease() {
        val old=gate.open(true); val next=gate.open(true)
        gate.close(old)
        assertSame(SelfDiagnostics.Unavailable,gate.read(old,true))
        assertEquals(fixture,gate.read(next,true))
    }
    @Test fun disconnectAndCloseInvalidate() {
        val token=gate.open(true); gate.close(token)
        assertSame(SelfDiagnostics.Unavailable,gate.read(token,true))
        val next=gate.open(true); gate.disconnect()
        assertSame(SelfDiagnostics.Unavailable,gate.read(next,true))
        assertEquals(0,reads)
    }
    @Test fun destroyedNeverReopens() {
        val token=gate.open(true); gate.destroy()
        assertNull(gate.open(true))
        assertSame(SelfDiagnostics.Unavailable,gate.read(token,true))
        assertEquals(0,reads)
    }
}
