package com.goreecloud.androidaccess

/** A closed, in-memory teaching model. Not an Android permission or caller authenticator. */
enum class Capability(val title: String) {
    DEVICE("Phone details"), PACKAGE("App list")
}
enum class DemoClient(val label: String) {
    STORE("Made-up shop"), DIAGNOSTICS("Made-up checker")
}
enum class Duration(val title: String, val millis: Long, val once: Boolean = false) {
    ONCE("One read", 60_000, true), FIVE("5 minutes", 300_000),
    FIFTEEN("15 minutes", 900_000), SIXTY("60 minutes", 3_600_000)
}
/** As it reads inside a sentence. */
val Capability.inWords get() = if (this == Capability.PACKAGE) "the app list" else "phone details"
enum class LabMode { STOPPED, ACTIVE, LOCKED }
enum class LockReason { COLD_START, USER, CLOCK, REVIEW_LIMIT }
data class Grant(val client: DemoClient, val capability: Capability, val expiresAt: Long, val once: Boolean)
/** GRANTED is the person's yes. ALLOWED is a read that happened because of it. */
enum class EventKind { LIFECYCLE, CONSENT, GRANTED, ALLOWED, DENIED, SECURITY }
data class Event(val sequence: Long, val kind: EventKind, val message: String)
internal const val DEMO_EVENT_LIMIT = 50
data class Review(val id: Long, val client: DemoClient, val capability: Capability, val expiresAt: Long)
data class Snapshot(val mode: LabMode, val grants: List<Grant>, val events: List<Event>, val review: Review?, val now: Long, val foreground: Boolean, val lockReason: LockReason?, val lastResult: DemoResult?)

class PolicyLab(private val clock: () -> Long) {
    private var mode = LabMode.LOCKED
    private var lockReason: LockReason? = LockReason.COLD_START
    private var foreground = false
    private val grants = mutableMapOf<Pair<DemoClient, Capability>, Grant>()
    private val events = ArrayDeque<Event>()
    private var sequence = 0L
    private var lastTime = -1L
    private var review: Review? = null
    private var reviewId = 0L
    private var lastResult: DemoResult? = null
    private fun log(kind: EventKind, message: String) {
        events.addFirst(Event(++sequence, kind, message))
        if (events.size > DEMO_EVENT_LIMIT) events.removeLast()
    }
    private fun now(): Long {
        val value = clock()
        if (value < 0L || value < lastTime || value > Long.MAX_VALUE - 3_600_000L) {
            grants.clear()
            review = null
            lastResult = null
            if (lockReason != LockReason.CLOCK) {
                mode = LabMode.LOCKED
                lockReason = LockReason.CLOCK
                log(EventKind.SECURITY, "Locked: this phone's clock jumped")
            }
            return -1L
        }
        lastTime = value
        if (review?.let { value >= it.expiresAt } == true) {
            review = null
            log(EventKind.CONSENT, "Nobody answered in time")
        }
        val expired = grants.values.filter { value >= it.expiresAt }
        expired.forEach { grants.remove(it.client to it.capability); if (lastResult?.client == it.client && lastResult?.capability == it.capability) lastResult = null; log(EventKind.CONSENT, it.client.label + "'s access to " + it.capability.inWords + " ran out") }
        return value
    }
    @Synchronized fun snapshot(): Snapshot {
        val time = now()
        return Snapshot(mode, grants.values.toList(), events.toList(), review, time, foreground, lockReason, lastResult)
    }
    @Synchronized fun enterForeground() {
        foreground = true
        now()
    }
    @Synchronized fun leaveForeground() {
        foreground = false
        val hadSession = mode == LabMode.ACTIVE || review != null || grants.isNotEmpty()
        grants.clear()
        review = null
        lastResult = null
        if (mode != LabMode.LOCKED) mode = LabMode.STOPPED
        if (hadSession) log(EventKind.SECURITY, "You left the app, so practice stopped")
    }
    @Synchronized fun start(): Boolean {
        if (now() < 0 || !foreground || mode != LabMode.STOPPED) return false
        mode = LabMode.ACTIVE
        log(EventKind.LIFECYCLE, "Practice started")
        return true
    }
    /** Grants, reviews and results exist only while active, so there is nothing else to stop or record. */
    @Synchronized fun stop() {
        if (mode != LabMode.ACTIVE) return
        grants.clear()
        review = null
        lastResult = null
        mode = LabMode.STOPPED
        log(EventKind.LIFECYCLE, "Practice stopped")
    }
    @Synchronized fun lockdown() = lock(LockReason.USER)
    private fun lock(reason: LockReason) {
        grants.clear()
        review = null
        lastResult = null
        mode = LabMode.LOCKED
        lockReason = reason
        log(EventKind.SECURITY, if (reason == LockReason.USER) "You locked practice" else "Practice locked itself")
    }
    @Synchronized fun reset(): Boolean {
        if (mode != LabMode.LOCKED || now() < 0 || !foreground || reviewId == Long.MAX_VALUE) return false
        mode = LabMode.STOPPED
        lockReason = null
        log(EventKind.SECURITY, "You unlocked practice")
        return true
    }
    @Synchronized fun beginReview(client: DemoClient, capability: Capability): Review? {
        val time = now()
        if (time < 0 || !foreground || mode != LabMode.ACTIVE || review != null || grants.containsKey(client to capability)) return null
        if (reviewId == Long.MAX_VALUE) { lock(LockReason.REVIEW_LIMIT); return null }
        return Review(++reviewId, client, capability, time + 60_000).also {
            review = it
            log(EventKind.CONSENT, client.label + " asked for " + capability.inWords)
        }
    }
    @Synchronized fun approve(reviewId: Long, duration: Duration): Boolean {
        val time = now()
        val pending = review
        if (time < 0 || !foreground || mode != LabMode.ACTIVE || pending == null || pending.id != reviewId) {
            log(EventKind.DENIED, "A late answer was refused")
            return false
        }
        review = null
        grants[pending.client to pending.capability] = Grant(pending.client, pending.capability, time + duration.millis, duration.once)
        log(EventKind.GRANTED, "You gave " + pending.client.label + " " + duration.title.replaceFirstChar { it.lowercase() })
        return true
    }
    @Synchronized fun cancelReview(reviewId: Long) {
        now()
        if (review?.id == reviewId) {
            review = null
            log(EventKind.CONSENT, "You closed the question")
        }
    }
    @Synchronized fun denyReview(reviewId: Long) {
        now()
        val pending = review ?: return
        if (pending.id == reviewId) {
            review = null
            deny(pending.client, pending.capability)
        }
    }
    @Synchronized fun deny(client: DemoClient, capability: Capability) {
        grants.remove(client to capability)
        if (lastResult?.client == client && lastResult?.capability == capability) lastResult = null
        if (review?.let { it.client == client && it.capability == capability } == true) review = null
        log(EventKind.DENIED, "You said no to " + client.label)
    }
    @Synchronized fun revoke(client: DemoClient, capability: Capability) {
        grants.remove(client to capability)
        if (lastResult?.client == client && lastResult?.capability == capability) lastResult = null
        if (review?.let { it.client == client && it.capability == capability } == true) review = null
        log(EventKind.CONSENT, "You unplugged " + client.label)
    }
    @Synchronized fun revokeAll(): Int {
        now()
        val count = grants.size
        grants.clear()
        review = null
        lastResult = null
        log(EventKind.SECURITY, "You unplugged everything")
        return count
    }
    /** Only clear fictional history in a foreground, stopped lab. Never erase an
     * active/locked session's evidence or modify authorization and recovery state. */
    @Synchronized internal fun clearStoppedDemoHistory(): Boolean {
        if (!foreground || mode != LabMode.STOPPED || grants.isNotEmpty() || review != null ||
            events.isEmpty() || now() < 0 || mode != LabMode.STOPPED) return false
        val removed = events.size
        events.clear()
        log(EventKind.LIFECYCLE, "You cleared $removed earlier entries")
        return true
    }
    @Synchronized fun clearResult() { lastResult = null }
    @Synchronized fun read(client: DemoClient, capability: Capability): DemoResult {
        val time = now()
        val key = client to capability
        val grant = grants[key]
        val reason = when {
            time < 0 -> DenialReason.CLOCK
            !foreground -> DenialReason.BACKGROUND
            mode == LabMode.LOCKED -> DenialReason.LOCKED
            mode != LabMode.ACTIVE -> DenialReason.INACTIVE
            grant == null -> DenialReason.NO_GRANT
            else -> null
        }
        val result = if (reason != null) {
            log(EventKind.DENIED, client.label + " was refused " + capability.inWords)
            DemoResult.Denied(client, capability, reason)
        } else {
            checkNotNull(grant)
            if (grant.once) grants.remove(key)
            log(EventKind.ALLOWED, client.label + " read " + capability.inWords)
            DemoResult.Allowed(client, capability, DemoPayload.forCapability(capability), grant.once)
        }
        // Never retain a result when the model is backgrounded or locked.
        lastResult = if (foreground && mode == LabMode.ACTIVE) result else null
        return result
    }
    @Synchronized fun request(client: DemoClient, capability: Capability): Boolean =
        read(client, capability) is DemoResult.Allowed
}
