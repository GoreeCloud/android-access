package com.goreecloud.androidaccess.helper

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings

/** What this phone reports about the two things a person has to do first. [debugging] is null when Android does not say. */
internal data class HelperSetup(val debugging: Boolean? = false, val cable: Boolean = false) {
    /** A code does nothing without USB debugging, so not knowing is no reason to hold it back. */
    val ready get() = debugging != false && cable

    companion object {
        /** Since its September 2026 update, Android 17 tells every app 0, also when USB debugging is on. */
        fun debugging(setting: Int, sdk: Int): Boolean? = if (setting == 1) true else if (sdk >= 37) null else false

        fun read(context: Context): HelperSetup {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            return HelperSetup(
                debugging(Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0), Build.VERSION.SDK_INT),
                // A computer can look like a charger, so either kind of cable counts.
                plugged == BatteryManager.BATTERY_PLUGGED_USB || plugged == BatteryManager.BATTERY_PLUGGED_AC)
        }

        fun openSettings(context: Context) {
            for (action in listOf(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, Settings.ACTION_SETTINGS)) {
                try {
                    return context.startActivity(Intent(action))
                } catch (_: ActivityNotFoundException) {
                    // Try the general settings next.
                }
            }
        }
    }
}

/** Plain words for the person. Pure, so tests can check every ending. */
internal object HelperWords {
    fun clock(millis: Long): String {
        val seconds = (millis.coerceAtLeast(0) + 999) / 1000
        return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
        else "%d:%02d".format(seconds / 60, seconds % 60)
    }

    fun length(millis: Long): String {
        val seconds = (millis / 1000).coerceAtLeast(1)
        fun count(n: Long, word: String) = if (n == 1L) "1 $word" else "$n ${word}s"
        return when {
            seconds < 60 -> count(seconds, "second")
            seconds < 3600 -> count(seconds / 60, "minute")
            else -> count(seconds / 3600, "hour") + (seconds / 60 % 60).let { if (it == 0L) "" else " " + count(it, "minute") }
        }
    }

    /** After a session that ran. */
    fun summary(end: HelperEnd): String {
        val why = when (end.reason) {
            "time-up" -> "Time was up. "
            "unplugged" -> "The cable was unplugged. "
            "lost" -> "The computer disconnected. "
            "no-answer", "bad-answer" -> "The helper gave a late or wrong answer, so it was stopped. "
            else -> ""
        }
        val read = when (end.answers) {
            0 -> "read nothing"
            1 -> "read one thing"
            2 -> "read two things"
            else -> "read three things"
        }
        return why + "It ran for ${length(end.ranMillis)}, $read and changed nothing."
    }

    /** After an attempt that was never allowed. */
    fun refusal(end: HelperEnd): Pair<String, String> = when (end.reason) {
        "wrong-code" -> "Wrong code" to "Nothing was allowed."
        "code-expired" -> "Code expired" to "Nobody used it. Nothing was allowed."
        "consent-expired" -> "No answer" to "You didn't choose in time. Nothing was allowed."
        else -> "Disconnected" to "The computer left first. Nothing was allowed."
    }

    fun label(operation: HelperOperation) = when (operation) {
        HelperOperation.ANDROID_VERSION -> "Android version"
        HelperOperation.ACTIVE_USER -> "Active user"
        HelperOperation.ACCESS_LEVEL -> "Access level"
    }

    fun value(answer: HelperAnswer) = when (answer.operation) {
        HelperOperation.ANDROID_VERSION -> answer.value
        HelperOperation.ACTIVE_USER -> if (answer.value == "0") "Owner" else "User ${answer.value}"
        HelperOperation.ACCESS_LEVEL -> if (answer.value == "2000") "Shell" else answer.value
    }
}
