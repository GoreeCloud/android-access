package com.goreecloud.androidaccess.helper

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import com.goreecloud.androidaccess.MainActivity
import com.goreecloud.androidaccess.R

/** Shows that the helper runs, with its own way to stop it. */
internal object HelperNotice {
    private const val CHANNEL = "helper"
    private const val ID = 1

    fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, leftMillis: Long) {
        if (!allowed(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Computer helper", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getBroadcast(context, 0, Intent(context, StopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(ID, Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_helper_notice)
            .setColor(0xFF1F6A55.toInt())
            .setContentTitle("Helper running")
            .setContentText("Your computer can read three things.")
            .setContentIntent(open)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(System.currentTimeMillis() + leftMillis)
            .setTimeoutAfter(leftMillis) // Goes away on time even if this process is gone.
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_helper_notice), "Stop everything", stop).build())
            .build())
    }

    fun clear(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)
}

/** The Stop button of the notification and the widget. Other apps cannot reach it. */
class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        HelperHost.stop()
        HelperNotice.clear(context)
        AccessWidget.refresh(context)
    }
}
