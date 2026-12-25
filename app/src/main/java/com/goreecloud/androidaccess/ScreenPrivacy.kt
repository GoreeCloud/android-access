package com.goreecloud.androidaccess

internal enum class ScreenshotMode(val title: String, val detail: String) {
    BLOCK("Block", "Pictures of this app stay blank"),
    UNTIL_LEAVING("Allow until I leave", "Never saved"),
    ALWAYS("Always allow", "Until you change it")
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
