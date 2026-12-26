package com.goreecloud.androidaccess.helper

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.goreecloud.androidaccess.DARK
import com.goreecloud.androidaccess.MainActivity
import com.goreecloud.androidaccess.PREFERENCES
import com.goreecloud.androidaccess.R
import com.goreecloud.androidaccess.SETUP_COMPLETE

/** Other people can see a home screen, so the widget says that something has access and never what was read. */
internal enum class WidgetState { NOT_SET_UP, NOTHING, WAITING, RUNNING }

internal fun widgetState(setUp: Boolean, phase: HelperPhase) = when {
    phase == HelperPhase.RUNNING -> WidgetState.RUNNING
    phase == HelperPhase.WAITING -> WidgetState.WAITING
    !setUp -> WidgetState.NOT_SET_UP
    else -> WidgetState.NOTHING
}

/** [TINY] has room for one thing only: the button when there is one. [NARROW] leaves out the phone, [SLIM] the word "left". [WIDE] starts where "Stop everything" fits. */
internal enum class WidgetSize(val width: Float, val height: Float) { TINY(40f, 40f), NARROW(220f, 40f), SLIM(250f, 40f), LONG(290f, 40f), SMALL(110f, 110f), WIDE(300f, 110f) }

/** The largest one that fits, as newer Android versions choose it by themselves. */
internal fun widgetSize(width: Int, height: Int) =
    WidgetSize.entries.filter { it.width <= width && it.height <= height }.maxByOrNull { it.width * it.height } ?: WidgetSize.TINY

/** How Settings can help with the widget. Some home screens do not let an app offer one. */
internal enum class WidgetPlace { OFFERED, ADDED, BY_HAND }

/** The app's one widget: does anything have access, and a way to stop it. */
class AccessWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = show(context, manager, ids)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) = show(context, manager, intArrayOf(id))

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TIME_UP) refresh(context) else super.onReceive(context, intent)
    }

    companion object {
        private const val TIME_UP = "com.goreecloud.androidaccess.helper.TIME_UP"

        internal fun place(context: Context): WidgetPlace {
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return WidgetPlace.BY_HAND
            return if (manager.getAppWidgetIds(ComponentName(context, AccessWidget::class.java)).isNotEmpty()) WidgetPlace.ADDED
                else if (manager.isRequestPinAppWidgetSupported) WidgetPlace.OFFERED else WidgetPlace.BY_HAND
        }

        /** Android asks the person before it puts anything on the home screen. */
        fun add(context: Context) {
            context.getSystemService(AppWidgetManager::class.java)?.requestPinAppWidget(ComponentName(context, AccessWidget::class.java), null, null)
        }

        fun refresh(context: Context) {
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AccessWidget::class.java))
            if (ids.isNotEmpty()) show(context, manager, ids)
        }

        /** If this process is gone when the time is up, the widget still has to say so. */
        fun refreshLater(context: Context, millis: Long?) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val later = PendingIntent.getBroadcast(context, 0, Intent(context, AccessWidget::class.java).setAction(TIME_UP), PendingIntent.FLAG_IMMUTABLE)
            if (millis == null) alarms.cancel(later)
            else alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + millis + 1_000, later)
        }

        private fun show(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val status = HelperHost.gate.status()
            val saved = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            val state = widgetState(saved.getBoolean(SETUP_COMPLETE, false), status.phase)
            // The same light or dark as the app, which has its own setting.
            val look = if (saved.getBoolean(DARK, true)) Dark else Light
            for (id in ids) {
                val views = if (Build.VERSION.SDK_INT >= 31) {
                    RemoteViews(WidgetSize.entries.associate { SizeF(it.width, it.height) to look.draw(context, it, state, status.leftMillis) })
                } else {
                    val space = manager.getAppWidgetOptions(id)
                    look.draw(context, widgetSize(space.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), space.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)), state, status.leftMillis)
                }
                manager.updateAppWidget(id, views)
            }
        }

        private val Dark = Look(HelperColors.Dark, R.drawable.widget_ground_dark, R.drawable.widget_square_dark,
            R.drawable.widget_button_stop_dark, R.drawable.widget_button_answer_dark, R.drawable.widget_button_open_dark,
            R.drawable.widget_phone_dark, R.drawable.widget_phone_running_dark, R.drawable.widget_phone_asking_dark,
            R.drawable.widget_slim_running_dark, R.drawable.widget_slim_asking_dark,
            R.drawable.widget_cable_wide_dark, R.drawable.widget_cable_small_dark, R.drawable.widget_cable_slim_dark)
        private val Light = Look(HelperColors.Light, R.drawable.widget_ground_light, R.drawable.widget_square_light,
            R.drawable.widget_button_stop_light, R.drawable.widget_button_answer_light, R.drawable.widget_button_open_light,
            R.drawable.widget_phone_light, R.drawable.widget_phone_running_light, R.drawable.widget_phone_asking_light,
            R.drawable.widget_slim_running_light, R.drawable.widget_slim_asking_light,
            R.drawable.widget_cable_wide_light, R.drawable.widget_cable_small_light, R.drawable.widget_cable_slim_light)
    }
}

private class Look(
    val colors: HelperColors, val ground: Int, val square: Int, val stop: Int, val answer: Int, val open: Int,
    val phone: Int, val running: Int, val asking: Int, val slimRunning: Int, val slimAsking: Int,
    val wideCable: Int, val smallCable: Int, val slimCable: Int,
) {
    fun draw(context: Context, size: WidgetSize, state: WidgetState, leftMillis: Long): RemoteViews {
        val flat = size < WidgetSize.SMALL
        val wide = size == WidgetSize.WIDE
        val largeWords = context.resources.configuration.fontScale > 1.15f
        val large = wide && state == WidgetState.RUNNING && largeWords
        val button = state != WidgetState.NOTHING
        val views = RemoteViews(context.packageName, when (state) {
            WidgetState.NOTHING -> if (flat) R.layout.widget_slim_idle else if (wide) R.layout.widget_wide_idle else R.layout.widget_small_idle
            WidgetState.RUNNING -> if (flat) R.layout.widget_slim_running else if (large) R.layout.widget_wide_running_large else if (wide) R.layout.widget_wide_running else R.layout.widget_small_running
            else -> if (flat) R.layout.widget_slim_button else if (wide) R.layout.widget_wide_button else R.layout.widget_small_button
        })
        views.setInt(android.R.id.background, "setBackgroundResource", ground)
        val app = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(android.R.id.background, app)
        if (flat) views.setImageViewResource(R.id.widget_phone, if (state == WidgetState.WAITING) slimAsking else slimRunning)
        else if (wide || state == WidgetState.NOTHING) views.setImageViewResource(R.id.widget_phone, when {
            large || state == WidgetState.NOTHING || state == WidgetState.NOT_SET_UP -> phone
            state == WidgetState.WAITING -> asking
            else -> running
        })
        if (state == WidgetState.NOTHING) views.setImageViewResource(R.id.widget_cable, if (flat) slimCable else if (wide) wideCable else smallCable)
        if (state == WidgetState.RUNNING) {
            views.setTextColor(R.id.widget_clock, colors.text.toArgb())
            views.setTextColor(R.id.widget_left, colors.soft.toArgb())
            views.setChronometerCountDown(R.id.widget_clock, true)
            views.setChronometer(R.id.widget_clock, SystemClock.elapsedRealtime() + leftMillis, null, true)
            if (wide && !large) views.setTextColor(R.id.widget_low, colors.soft.toArgb())
            if (size == WidgetSize.SMALL) views.setTextColor(R.id.widget_title, colors.mint.toArgb())
        } else {
            views.setTextColor(R.id.widget_title, colors.text.toArgb())
            views.setTextViewText(R.id.widget_title, context.getString(when (state) {
                WidgetState.NOTHING -> R.string.widget_nothing
                WidgetState.NOT_SET_UP -> R.string.widget_not_set_up
                else -> if (wide) R.string.widget_waiting else R.string.widget_is_waiting
            }))
        }
        if (button) {
            val stops = state == WidgetState.RUNNING; val answers = state == WidgetState.WAITING
            views.setInt(R.id.widget_button, "setBackgroundResource", if (stops) stop else if (answers) answer else open)
            views.setTextColor(R.id.widget_button_text, (if (stops) colors.onStop else if (answers) colors.onCable else colors.onMint).toArgb())
            views.setTextViewText(R.id.widget_button_text, context.getString(when {
                stops -> if (wide) R.string.widget_stop else R.string.widget_stop_short
                answers -> if (wide && !largeWords) R.string.widget_answer else R.string.widget_answer_short
                else -> if (wide && !largeWords) R.string.widget_open else R.string.widget_open_short
            }))
            if (stops) views.setTextViewCompoundDrawablesRelative(R.id.widget_button_text, square, 0, 0, 0)
            views.setOnClickPendingIntent(R.id.widget_button,
                if (stops) PendingIntent.getBroadcast(context, 0, Intent(context, StopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE) else app)
        }
        if (flat) {
            // Always said in full: a resized widget keeps what the other flat size hid.
            val tiny = size == WidgetSize.TINY
            fun show(id: Int, shown: Boolean) = views.setViewVisibility(id, if (shown) View.VISIBLE else View.GONE)
            show(R.id.widget_phone, size >= WidgetSize.SLIM)
            if (state == WidgetState.RUNNING) show(R.id.widget_left, size == WidgetSize.LONG)
            show(R.id.widget_middle, !tiny || !button)
            if (!button) show(R.id.widget_cable, !tiny)
            fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
            // Room at the end for the button's edge, or for the loose plug.
            views.setViewPadding(R.id.widget_row, dp(if (tiny) if (button) 5 else 12 else 14), 0, dp(if (tiny) 5 else if (button) 10 else 84), 0)
        }
        return views
    }
}
