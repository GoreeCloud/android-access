package com.goreecloud.androidaccess

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Process

/** Bound only, nonexported, same-process, own-package read only. No custom Binder transactions. */
class InspectionService : Service() {
    private val gate = InspectionGate { SelfDiagnostics.read(applicationContext) }
    private fun localCaller() = Binder.getCallingUid() == Process.myUid() &&
        Binder.getCallingPid() == Process.myPid()
    internal inner class LocalBinder : Binder() {
        fun open() = gate.open(localCaller())
        fun inspect(lease: InspectionGate.Lease?) = gate.read(lease, localCaller())
        fun close(lease: InspectionGate.Lease?) { if (localCaller()) gate.close(lease) }
    }
    override fun onBind(intent: Intent): IBinder = LocalBinder()
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
    override fun onUnbind(intent: Intent?): Boolean {
        gate.disconnect()
        return false
    }
    override fun onDestroy() {
        gate.destroy()
        super.onDestroy()
    }
}
