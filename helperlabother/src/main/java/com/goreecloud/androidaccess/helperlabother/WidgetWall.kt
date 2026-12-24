package com.goreecloud.androidaccess.helperlabother

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout

/** Test-only. Shows Android Access's widget in each of its sizes, as a home screen would. */
class WidgetWall : Activity() {
    private lateinit var host: AppWidgetHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val wall = FrameLayout(this).apply { setBackgroundColor(Color.rgb(0x5B, 0x72, 0x7A)) }
        setContentView(wall)
        window.decorView.windowInsetsController?.hide(android.view.WindowInsets.Type.systemBars())
        host = AppWidgetHost(this, 1).apply { deleteHost() }
        val manager = AppWidgetManager.getInstance(this)
        val widget = ComponentName("com.goreecloud.androidaccess", "com.goreecloud.androidaccess.helper.AccessWidget")
        fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
        // Left, top, width and height in dp.
        for ((left, top, width, height) in listOf(listOf(24, 60, 342, 164), listOf(24, 240, 164, 164), listOf(202, 240, 110, 60), listOf(24, 420, 342, 76), listOf(24, 512, 342, 210))) {
            val id = host.allocateAppWidgetId()
            check(manager.bindAppWidgetIdIfAllowed(id, widget)) { "The test must allow this host first" }
            val view: View = host.createView(applicationContext, id, manager.getAppWidgetInfo(id)).apply {
                setPadding(0, 0, 0, 0)
                updateAppWidgetSize(Bundle(), listOf(SizeF(width.toFloat(), height.toFloat())))
            }
            wall.addView(view, FrameLayout.LayoutParams(dp(width), dp(height)).apply { leftMargin = dp(left); topMargin = dp(top) })
        }
    }

    override fun onStart() { super.onStart(); host.startListening() }
    override fun onStop() { host.stopListening(); super.onStop() }
}
