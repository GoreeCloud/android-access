package com.goreecloud.androidaccess

import android.content.Context
import android.os.Build
import android.os.UserManager

/** Public API, current Android user only. No debugging setting reads, identifiers or writes. */
internal object ActivationEnvironment {
    fun inspect(context: Context): ActivationReadiness {
        val user = context.getSystemService(UserManager::class.java)
        fun observe(check: () -> Boolean): Observation = try {
            if (check()) Observation.YES else Observation.NO
        } catch (_: SecurityException) {
            Observation.UNKNOWN
        } catch (_: IllegalStateException) {
            Observation.UNKNOWN
        }
        val restricted = if (user == null) Observation.UNKNOWN else observe {
            user.hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES)
        }
        val managed = if (user == null) Observation.UNKNOWN else observe { user.isManagedProfile }
        return ActivationReadiness.assess(Build.VERSION.SDK_INT, restricted, managed)
    }
}
