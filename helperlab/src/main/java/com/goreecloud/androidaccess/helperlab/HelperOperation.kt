package com.goreecloud.androidaccess.helperlab

/** Everything the helper can do: a fixed command, a strict answer and a time limit. */
enum class HelperOperation(val command: List<String>, private val answer: Regex, val limitMillis: Long) {
    ANDROID_LEVEL(listOf("/system/bin/getprop", "ro.build.version.sdk"), Regex("[0-9]{2}"), 5_000),
    CURRENT_USER(listOf("/system/bin/am", "get-current-user"), Regex("[0-9]{1,4}"), 10_000),
    SHELL_IDENTITY(listOf("/system/bin/id", "-u"), Regex("[0-9]{1,6}"), 5_000),

    /** Only waits, so stopping a command on the device can be proved. */
    WAIT(listOf("/system/bin/sleep", "47"), Regex(""), 40_000);

    fun accepts(text: String) = answer.matches(text)
}
