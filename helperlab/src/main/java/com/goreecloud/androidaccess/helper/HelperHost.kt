package com.goreecloud.androidaccess.helper

import android.content.Context
import android.os.SystemClock
import java.util.concurrent.LinkedBlockingQueue

/** The test lab's side of the shared helper code. */
object HelperHost {
    const val AUTHORITY = "com.goreecloud.androidaccess.helperlab"

    /** What the gate decided, for the test run to wait on. */
    val decisions = LinkedBlockingQueue<String>()
    val gate = HelperGate(SystemClock::elapsedRealtime, decisions::add)

    fun onProcessStart(context: Context) = Unit
}
