package com.goreecloud.androidaccess.helper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import kotlin.concurrent.thread

/** The app's side of the helper. It holds the one gate and watches a running session. */
object HelperHost {
    const val AUTHORITY = "com.goreecloud.androidaccess.helper"

    val gate = HelperGate(SystemClock::elapsedRealtime)

    /** Shown on screen while an offer is open. It is useless after one attempt. */
    @Volatile var code = ""
        private set

    /** A new process has no session, so a notification from an old one would be wrong. */
    fun onProcessStart(context: Context) = HelperNotice.clear(context)

    fun newCode() {
        code = gate.offer()
    }

    fun stop(reason: String = "stopped") = gate.stop(reason)

    /** Starts the session the person just allowed, reads the fixed list once and watches until it ends. */
    fun allow(context: Context, lifetimeMillis: Long) {
        val app = context.applicationContext
        try {
            gate.allow(lifetimeMillis)
        } catch (_: Refused) {
            return // The helper left first. The status says why.
        }
        thread(name = "helper-session", isDaemon = true) {
            val unplugged = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = gate.stop("unplugged")
            }
            app.registerReceiver(unplugged, IntentFilter(Intent.ACTION_POWER_DISCONNECTED))
            HelperNotice.show(app, gate.status().leftMillis)
            try {
                HelperOperation.entries.forEach(gate::perform)
            } catch (_: Refused) {
                // The session ended. The status says why.
            }
            while (gate.status().phase == HelperPhase.RUNNING) Thread.sleep(500)
            app.unregisterReceiver(unplugged)
            HelperNotice.clear(app)
        }
    }
}
