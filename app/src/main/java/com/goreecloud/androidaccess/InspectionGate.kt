package com.goreecloud.androidaccess

/** Single active in-process inspection lease. No privileged authorization. */
internal class InspectionGate(private val readOwnPackage: () -> SelfDiagnostics) {
    internal class Lease internal constructor()
    private var active: Lease? = null
    private var destroyed = false
    @Synchronized fun open(sameProcess: Boolean): Lease? {
        if (destroyed || !sameProcess) return null
        return Lease().also { active = it }
    }
    @Synchronized fun read(lease: Lease?, sameProcess: Boolean): SelfDiagnostics {
        if (destroyed || !sameProcess || lease == null || active !== lease) return SelfDiagnostics.Unavailable
        return readOwnPackage()
    }
    @Synchronized fun close(lease: Lease?) { if (active === lease) active = null }
    @Synchronized fun disconnect() { active = null }
    @Synchronized fun destroy() { active = null; destroyed = true }
}
