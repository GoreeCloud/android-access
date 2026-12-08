package com.goreecloud.androidaccess

/** A closed, in-memory teaching model. Not an Android permission or caller authenticator. */
enum class Capability(val title: String) {
    DEVICE("Read fictional device information"), PACKAGE("Read fictional package information")
}
enum class DemoClient(val label: String) {
    STORE("Demo package client"), DIAGNOSTICS("Demo diagnostics client")
}
enum class Duration(val title: String, val millis: Long, val once: Boolean = false) {
    ONCE("One operation", 60_000, true), FIVE("5 minutes", 300_000),
    FIFTEEN("15 minutes", 900_000), SIXTY("60 minutes", 3_600_000)
}
enum class LabMode { STOPPED, ACTIVE, LOCKED }
data class Grant(val client: DemoClient, val capability: Capability, val expiresAt: Long, val once: Boolean)
data class Event(val sequence: Long, val message: String)
data class Snapshot(val mode: LabMode, val grants: List<Grant>, val events: List<Event>)

class PolicyLab(private val clock: () -> Long) {
    private var mode = LabMode.STOPPED
    private val grants = mutableMapOf<Pair<DemoClient, Capability>, Grant>()
    private val events = ArrayDeque<Event>()
    private var sequence = 0L
    private var lastTime = -1L
    private fun log(message: String) {
        events.addFirst(Event(++sequence, message))
        if (events.size > 50) events.removeLast()
    }
    private fun now(): Long {
        val value = clock()
        if (value < 0L || value < lastTime || value > Long.MAX_VALUE - 3_600_000L) {
            grants.clear()
            if (mode != LabMode.LOCKED) {
                mode = LabMode.LOCKED
                log("Clock anomaly: all demo grants revoked")
            }
            return -1L
        }
        lastTime = value
        val expired = grants.values.filter { value >= it.expiresAt }
        expired.forEach { grants.remove(it.client to it.capability); log("Expired: " + it.capability.title) }
        return value
    }
    @Synchronized fun snapshot(): Snapshot {
        now()
        return Snapshot(mode, grants.values.toList(), events.toList())
    }
    @Synchronized fun start(): Boolean {
        if (now() < 0 || mode != LabMode.STOPPED) return false
        mode = LabMode.ACTIVE
        log("Simulation started")
        return true
    }
    @Synchronized fun stop() {
        grants.clear()
        if (mode != LabMode.LOCKED) mode = LabMode.STOPPED
        log("Simulation stopped; all demo grants revoked")
    }
    @Synchronized fun lockdown() {
        grants.clear()
        mode = LabMode.LOCKED
        log("Lockdown: all demo grants revoked")
    }
    @Synchronized fun reset(): Boolean {
        if (mode != LabMode.LOCKED || now() < 0) return false
        mode = LabMode.STOPPED
        log("Lockdown cleared; simulation remains stopped")
        return true
    }
    @Synchronized fun grant(client: DemoClient, capability: Capability, duration: Duration): Boolean {
        val time = now()
        if (time < 0 || mode != LabMode.ACTIVE) { log("Denied: simulation inactive"); return false }
        grants[client to capability] = Grant(client, capability, time + duration.millis, duration.once)
        log("Approved " + client.label + ": " + capability.title)
        return true
    }
    @Synchronized fun deny(client: DemoClient, capability: Capability) {
        grants.remove(client to capability)
        log("Denied and revoked " + client.label + ": " + capability.title)
    }
    @Synchronized fun revoke(client: DemoClient, capability: Capability) {
        grants.remove(client to capability)
        log("Revoked " + client.label + ": " + capability.title)
    }
    @Synchronized fun request(client: DemoClient, capability: Capability): Boolean {
        val time = now()
        val key = client to capability
        val grant = grants[key]
        if (time < 0 || mode != LabMode.ACTIVE || grant == null) {
            log("Denied demo request: " + client.label + " / " + capability.title)
            return false
        }
        if (grant.once) grants.remove(key)
        log("Allowed fictional read: " + client.label + " / " + capability.title)
        return true
    }
}
