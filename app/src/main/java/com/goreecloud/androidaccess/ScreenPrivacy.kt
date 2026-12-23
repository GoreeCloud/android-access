package com.goreecloud.androidaccess

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class ScreenshotMode(val title: String, val detail: String) {
    BLOCK("Block screenshots", "Captures of this app are blank."),
    UNTIL_LEAVING("Allow until I leave", "Blocks again when you leave the app."),
    ALWAYS("Always allow", "Stays on until you change it.")
}

/** The person's choice about pictures of this app. It never changes any other access. */
internal data class ScreenPrivacy(
    val mode: ScreenshotMode = ScreenshotMode.BLOCK,
    val hideFromRecents: Boolean = true,
) {
    val blocked get() = mode == ScreenshotMode.BLOCK
    val recentsPicture get() = mode == ScreenshotMode.ALWAYS && !hideFromRecents

    fun afterLeaving() = if (mode == ScreenshotMode.UNTIL_LEAVING) copy(mode = ScreenshotMode.BLOCK) else this

    /** Only a lasting choice is stored. A temporary one is saved as blocked. */
    val storedMode get() = if (mode == ScreenshotMode.ALWAYS) mode.name else ScreenshotMode.BLOCK.name

    companion object {
        const val MODE = "screenshot_mode"
        const val HIDE_FROM_RECENTS = "hide_from_recents"

        /** Anything missing, unknown or of the wrong type counts as blocked and hidden. */
        fun restore(stored: Map<String, *>) = ScreenPrivacy(
            if (stored[MODE] == ScreenshotMode.ALWAYS.name) ScreenshotMode.ALWAYS else ScreenshotMode.BLOCK,
            stored[HIDE_FROM_RECENTS] as? Boolean ?: true)
    }
}

@Composable internal fun ScreenPrivacyChoices(privacy: ScreenPrivacy, separateRecents: Boolean, onChange: (ScreenPrivacy) -> Unit) {
    Text("Screenshots", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    Text("This also covers screen recording and screen sharing. Allowing it can expose what is on screen, such as report text.",
        style = MaterialTheme.typography.bodySmall)
    Column(Modifier.selectableGroup()) {
        ScreenshotMode.entries.forEach { mode ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .selectable(selected = privacy.mode == mode, role = Role.RadioButton) { onChange(privacy.copy(mode = mode)) }
                .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = privacy.mode == mode, onClick = null)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(mode.title)
                    Text(mode.detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (!separateRecents) {
        Text("On this Android version, the recent apps picture follows the choice above.",
            style = MaterialTheme.typography.bodySmall)
    } else if (privacy.mode == ScreenshotMode.ALWAYS) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = privacy.hideFromRecents, role = Role.Switch) { onChange(privacy.copy(hideFromRecents = it)) },
            verticalAlignment = Alignment.CenterVertically) {
            Text("Hide in recent apps", Modifier.weight(1f))
            Switch(checked = privacy.hideFromRecents, onCheckedChange = null)
        }
    }
}
