package com.goreecloud.androidaccess

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Main-thread activity-owned connection; callbacks from retired connections are ignored. */
internal class InspectionConnection(private val context: Context) {
    enum class State { DISCONNECTED, CONNECTING, CONNECTED, UNAVAILABLE }
    var state by mutableStateOf(State.DISCONNECTED)
        private set
    private var connection: ServiceConnection? = null
    private var binder: InspectionService.LocalBinder? = null
    private var lease: InspectionGate.Lease? = null
    private val handler = Handler(Looper.getMainLooper())
    private var timeout: Runnable? = null
    private fun cancelTimeout() {
        timeout?.let(handler::removeCallbacks)
        timeout = null
    }
    fun connect() {
        if (connection != null) return
        val candidate = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                if (connection !== this) return
                val local = service as? InspectionService.LocalBinder
                val token = local?.open()
                if (local == null || token == null) {
                    disconnect(State.UNAVAILABLE)
                    return
                }
                cancelTimeout()
                binder = local
                lease = token
                state = State.CONNECTED
            }
            override fun onServiceDisconnected(name: ComponentName) {
                if (connection === this) disconnect(State.UNAVAILABLE)
            }
            override fun onBindingDied(name: ComponentName) {
                if (connection === this) disconnect(State.UNAVAILABLE)
            }
            override fun onNullBinding(name: ComponentName) {
                if (connection === this) disconnect(State.UNAVAILABLE)
            }
        }
        connection = candidate
        state = State.CONNECTING
        try {
            if (!context.bindService(Intent(context, InspectionService::class.java), candidate, Context.BIND_AUTO_CREATE)) {
                disconnect(State.UNAVAILABLE)
            } else {
                val task = Runnable {
                    if (connection === candidate && state == State.CONNECTING) disconnect(State.UNAVAILABLE)
                }
                timeout = task
                handler.postDelayed(task, 5000)
            }
        } catch (_: SecurityException) {
            disconnect(State.UNAVAILABLE)
        }
    }
    fun inspect(): SelfDiagnostics {
        if (state != State.CONNECTED) return SelfDiagnostics.Unavailable
        return binder?.inspect(lease) ?: SelfDiagnostics.Unavailable
    }
    fun disconnect(finalState: State = State.DISCONNECTED) {
        cancelTimeout()
        val old = connection
        connection = null
        binder?.close(lease)
        binder = null
        lease = null
        state = finalState
        if (old != null) {
            try { context.unbindService(old) } catch (_: IllegalArgumentException) { }
        }
    }
}
