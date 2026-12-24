package com.goreecloud.androidaccess

/** Closed synthetic response vocabulary. Never reads device or installed package data. */
enum class DenialReason(val explanation: String) {
    CLOCK("This phone's clock jumped"), BACKGROUND("The app is not open"),
    LOCKED("Practice is locked"), INACTIVE("Practice is stopped"),
    NO_GRANT("It has no access")
}
sealed interface DemoPayload {
    data class Device(val model: String, val api: Int) : DemoPayload
    data class Package(val name: String, val version: String) : DemoPayload
    companion object {
        internal fun forCapability(capability: Capability): DemoPayload = when (capability) {
            Capability.DEVICE -> Device("Made-up phone", 36)
            Capability.PACKAGE -> Package("example.demo.package", "1.0-demo")
        }
    }
}
sealed interface DemoResult {
    val client: DemoClient
    val capability: Capability
    data class Allowed(override val client: DemoClient, override val capability: Capability,
        val payload: DemoPayload, val consumed: Boolean) : DemoResult
    data class Denied(override val client: DemoClient, override val capability: Capability,
        val reason: DenialReason) : DemoResult
}
