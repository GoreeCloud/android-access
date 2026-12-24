package com.goreecloud.androidaccess.helperlabother

import android.app.Activity
import android.app.Instrumentation
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo

/** Another app that tries to join with a valid one-time code. It also presses buttons in the notifications for the test. */
class OtherRun : Instrumentation() {
    private var value: String? = null
    private var target: String? = null
    private var press: String? = null

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        value = arguments?.getString("value")
        target = arguments?.getString("target")
        press = arguments?.getString("press")
        start()
    }

    override fun onStart() {
        val result = Bundle()
        result.putString("reply", press?.let(::pressInNotifications) ?: try {
            val reply = context.contentResolver.call(Uri.parse("content://$target"), "join", value, null)
            reply?.getString("state") + " " + reply?.getString("reason")
        } catch (_: SecurityException) {
            "blocked by permission"
        })
        finish(Activity.RESULT_OK, result)
    }

    /** `uiautomator dump` waits for a still screen, and a notification that counts down never is. This does not wait. */
    private fun pressInNotifications(text: String): String {
        val until = SystemClock.uptimeMillis() + 15_000
        while (SystemClock.uptimeMillis() < until) {
            val button = uiAutomation.rootInActiveWindow?.takeIf { it.packageName == "com.android.systemui" }
                ?.findAccessibilityNodeInfosByText(text)?.firstOrNull { it.isVisibleToUser && it.isClickable }
            if (button != null) return if (button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) "pressed" else "press failed"
            SystemClock.sleep(300)
        }
        return "not found"
    }
}
