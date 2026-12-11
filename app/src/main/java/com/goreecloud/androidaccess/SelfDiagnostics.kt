package com.goreecloud.androidaccess

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

/** Reads only the application's own package metadata using public, unprivileged APIs. */
sealed interface SelfDiagnostics {
    data class Available(val version: String, val code: Long, val runtimeApi: Int,
        val targetApi: Int, val minApi: Int, val permissionCount: Int, val debuggable: Boolean) : SelfDiagnostics
    data object Unavailable : SelfDiagnostics
    companion object {
        @Suppress("DEPRECATION")
        fun read(context: Context): SelfDiagnostics {
            return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= 33)
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            else pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            val app = info.applicationInfo ?: return Unavailable
            Available(info.versionName.orEmpty(), info.longVersionCode, Build.VERSION.SDK_INT,
                app.targetSdkVersion, app.minSdkVersion, info.requestedPermissions?.size ?: 0,
                app.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        } catch (_: PackageManager.NameNotFoundException) {
            Unavailable
        } catch (_: SecurityException) {
            Unavailable
        }
        }
    }
}
