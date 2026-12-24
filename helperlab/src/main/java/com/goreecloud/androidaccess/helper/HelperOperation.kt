package com.goreecloud.androidaccess.helper

/** Everything the helper can do in the test lab: a fixed command, a strict answer and a time limit. */
enum class HelperOperation(val command: List<String>, private val answer: Regex, val limitMillis: Long) {
    ANDROID_VERSION(listOf("/system/bin/getprop", "ro.build.version.release"), Regex("[0-9]{1,2}(\\.[0-9]{1,2}){0,2}"), 5_000),
    ACTIVE_USER(listOf("/system/bin/am", "get-current-user"), Regex("[0-9]{1,4}"), 10_000),
    ACCESS_LEVEL(listOf("/system/bin/id", "-u"), Regex("[0-9]{1,6}"), 5_000),

    /** Only waits, so stopping a command on the device can be proved. The real app has no such operation. */
    WAIT(listOf("/system/bin/sleep", "47"), Regex(""), 40_000);

    fun accepts(text: String) = answer.matches(text)
}
