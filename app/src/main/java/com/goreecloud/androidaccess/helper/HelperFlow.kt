package com.goreecloud.androidaccess.helper

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** What the screens show. The gate decides everything; this only mirrors it. */
@Stable internal class HelperView {
    var status by mutableStateOf(HelperHost.gate.status())
        private set
    private var seen by mutableStateOf<HelperEnd?>(null)

    val running get() = status.phase == HelperPhase.RUNNING

    /** An ending the person has not seen yet. */
    val ending get() = status.ended?.takeIf { it !== seen && status.phase == HelperPhase.IDLE }

    fun refresh() {
        status = HelperHost.gate.status()
    }

    fun dismissEnding() {
        seen = status.ended
    }

    /** The person's own choice needs no message. */
    fun stopQuietly(reason: String) {
        HelperHost.stop(reason)
        refresh()
        dismissEnding()
    }

    fun newCode() {
        HelperHost.newCode()
        refresh()
    }

    fun stop(reason: String = "stopped") {
        HelperHost.stop(reason)
        refresh()
    }
}

/** True while a full helper screen covers the app. */
internal fun coversApp(view: HelperView, open: Boolean) =
    view.ending != null || view.status.phase == HelperPhase.WAITING || (open && !view.running)

@Composable internal fun HelperFlow(view: HelperView, setup: HelperSetup, colors: HelperColors, onOpen: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var time by rememberSaveable { mutableStateOf(HelperTime.SHORT) }
    fun allow() {
        HelperHost.allow(context, time.millis)
        view.refresh()
        time = HelperTime.SHORT
        onClose()
    }
    // The answer about notifications does not change what the person just allowed.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allow() }
    val ending = view.ending
    fun close() {
        view.dismissEnding()
        onClose()
    }
    when {
        ending != null && ending.ranMillis > 0 -> {
            BackHandler { close() }
            StoppedScreen(colors, ending, setup.debugging, { HelperSetup.openSettings(context) }, { onOpen(); view.dismissEnding() }, ::close)
        }
        ending != null -> {
            BackHandler { close() }
            RefusedScreen(colors, HelperHost.code, ending, { onOpen(); view.newCode() }, ::close)
        }
        view.status.phase == HelperPhase.OFFERED -> {
            fun cancel() { view.stopQuietly("cancelled") }
            BackHandler { cancel() }
            CodeScreen(colors, HelperHost.code, view.status, view::newCode, ::cancel)
        }
        view.status.phase == HelperPhase.WAITING -> {
            fun deny() {
                view.stopQuietly("denied")
                onClose()
            }
            BackHandler { deny() }
            ConsentScreen(colors, time, { time = it }, {
                if (Build.VERSION.SDK_INT >= 33 && !HelperNotice.allowed(context)) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else allow()
            }, ::deny)
        }
        else -> {
            BackHandler { onClose() }
            ConnectScreen(colors, setup, { HelperSetup.openSettings(context) }, view::newCode, onClose)
        }
    }
}

@Composable internal fun rememberHelperView() = remember { HelperView() }
