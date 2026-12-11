package com.goreecloud.androidaccess

/** A local compatibility assessment, never authorization or an activation token. */
internal enum class Observation { YES, NO, UNKNOWN }
internal enum class ActivationBlock {
    UNSUPPORTED_ANDROID, POLICY_RESTRICTED, MANAGED_PROFILE, POLICY_UNKNOWN, BACKEND_NOT_IMPLEMENTED
}
internal data class ActivationReadiness(
    val api: Int,
    val debuggingRestricted: Observation,
    val managedProfile: Observation,
    val block: ActivationBlock
) {
    companion object {
        fun assess(api: Int, restricted: Observation, managed: Observation): ActivationReadiness {
            val block = when {
                api < 30 -> ActivationBlock.UNSUPPORTED_ANDROID
                restricted == Observation.YES -> ActivationBlock.POLICY_RESTRICTED
                managed == Observation.YES -> ActivationBlock.MANAGED_PROFILE
                restricted == Observation.UNKNOWN || managed == Observation.UNKNOWN -> ActivationBlock.POLICY_UNKNOWN
                else -> ActivationBlock.BACKEND_NOT_IMPLEMENTED
            }
            return ActivationReadiness(api, restricted, managed, block)
        }
    }
}
