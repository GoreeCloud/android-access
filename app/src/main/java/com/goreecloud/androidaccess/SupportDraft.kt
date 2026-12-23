package com.goreecloud.androidaccess

/** A bounded, local-only report. Nothing is submitted or persisted by this model. */
data class SupportDraft(
    val summary: String = "",
    val steps: String = "",
    val expected: String = "",
    val actual: String = "",
    val includeBuild: Boolean = false
) {
    /** Even an incomplete or whitespace-only edit is user input worth confirming before loss. */
    val hasInput: Boolean get() = summary.isNotEmpty() || steps.isNotEmpty() ||
        expected.isNotEmpty() || actual.isNotEmpty() || includeBuild
    val valid: Boolean get() = summary.isNotBlank() && summary.length <= 120 &&
        steps.length <= 1600 && expected.length <= 800 && actual.length <= 1600 &&
        actual.isNotBlank() && steps.isNotBlank()
    fun render(build: SelfDiagnostics.Available?): String? {
        if (!valid) return null
        return buildString {
            appendLine("Android Access — bug report")
            appendLine("Summary: " + summary.trim())
            appendLine()
            appendLine("Steps to reproduce:")
            appendLine(steps.trim())
            appendLine()
            appendLine("Expected behavior:")
            appendLine(expected.trim().ifEmpty { "Not specified" })
            appendLine()
            appendLine("Actual behavior:")
            appendLine(actual.trim())
            if (includeBuild && build != null) {
                appendLine()
                appendLine("Optional local build details:")
                appendLine("Version: ${build.version} (${build.code})")
                appendLine("Runtime API: ${build.runtimeApi}; target API: ${build.targetApi}; minimum API: ${build.minApi}")
                appendLine("Declared permissions: ${build.permissionCount}")
                appendLine("Debuggable: ${build.debuggable}")
            }
        }.trimEnd()
    }
}
