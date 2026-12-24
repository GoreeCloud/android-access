package com.goreecloud.androidaccess.helperlabother

import android.app.Activity
import android.app.Instrumentation
import android.net.Uri
import android.os.Bundle

/** Another app that tries to join with a valid one-time value. */
class OtherRun : Instrumentation() {
    private var value: String? = null
    private var target: String? = null

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        value = arguments?.getString("value")
        target = arguments?.getString("target")
        start()
    }

    override fun onStart() {
        val result = Bundle()
        result.putString("reply", try {
            val reply = context.contentResolver.call(Uri.parse("content://$target"), "join", value, null)
            reply?.getString("state") + " " + reply?.getString("reason")
        } catch (_: SecurityException) {
            "blocked by permission"
        })
        finish(Activity.RESULT_OK, result)
    }
}
