package com.goreecloud.androidaccess.helper

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** A short fixed reason. It never carries caller input. */
class Refused(val reason: String) : Exception(reason)

enum class HelperPhase { IDLE, OFFERED, WAITING, RUNNING }

data class HelperAnswer(val operation: HelperOperation, val value: String)

/** How the last offer or session ended. [ranMillis] is zero if nothing was ever allowed. */
data class HelperEnd(val reason: String, val ranMillis: Long, val answers: Int)

data class HelperStatus(
    val phase: HelperPhase,
    val leftMillis: Long,
    val lifetimeMillis: Long,
    val answers: List<HelperAnswer>,
    val ended: HelperEnd?,
)

/**
 * Decides whether a caller is the helper this app asked for, and what it may do.
 *
 * The user ID must come from Android, never from the caller. A helper with the right code
 * can still do nothing until [allow]. Everything is kept in memory, so a restart ends it all.
 */
class HelperGate(
    private val now: () -> Long,
    private val onDecision: (String) -> Unit = {},
    private val random: SecureRandom = SecureRandom(),
) {
    class Work(val number: Int, val operation: HelperOperation)

    private class Secret(val digest: ByteArray, val starts: Long, val ends: Long)
    private class Request(val work: Work, val ends: Long) {
        var taken = false
        var answer: String? = null
    }

    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var offer: Secret? = null
    private var session: Secret? = null
    private var allowed: LongRange? = null
    private var lastSeen = 0L
    private var request: Request? = null
    private var answers = emptyList<HelperAnswer>()
    private var ended: HelperEnd? = null
    private var count = 0

    fun status(): HelperStatus = lock.withLock {
        expire()
        val until = allowed?.last ?: session?.ends ?: offer?.ends
        val phase = when {
            allowed != null -> HelperPhase.RUNNING
            session != null -> HelperPhase.WAITING
            offer != null -> HelperPhase.OFFERED
            else -> HelperPhase.IDLE
        }
        val starts = allowed?.first ?: session?.starts ?: offer?.starts ?: 0
        HelperStatus(phase, until?.let { it - now() } ?: 0, until?.let { it - starts } ?: 0, answers, ended)
    }

    /** Creates a one-time code for one helper. Ends any earlier offer or session. */
    fun offer(lifetimeMillis: Long = CODE_MILLIS): String = lock.withLock {
        end("replaced")
        ended = null
        answers = emptyList()
        val code = String(CharArray(CODE_LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })
        offer = Secret(digest(code), now(), now() + lifetimeMillis)
        code
    }

    /** The person's yes. Only a helper that is waiting now can be allowed. */
    fun allow(lifetimeMillis: Long) = lock.withLock {
        expire()
        if (session == null || allowed != null) throw Refused(ended?.reason ?: "no-session")
        allowed = now()..now() + lifetimeMillis
        changed.signalAll()
    }

    /** Ends the session and any open offer now, including work in progress. */
    fun stop(reason: String = "stopped") = lock.withLock { end(reason) }

    /** Stops the current work. The session stays open. */
    fun cancel() = lock.withLock {
        request = null
        changed.signalAll()
    }

    /** Asks the helper for one fixed operation and waits for a valid answer. */
    fun perform(operation: HelperOperation): String {
        lock.withLock {
            openSession()
            if (allowed == null) throw Refused("not-allowed")
            if (request != null) throw Refused("busy")
            val mine = Request(Work(++count, operation), now() + operation.limitMillis + SLACK_MILLIS)
            request = mine
            changed.signalAll()
            while (true) {
                val answer = mine.answer
                if (answer != null) {
                    request = null
                    return answer
                }
                openSession()
                if (request !== mine) throw Refused("cancelled")
                if (now() >= mine.ends) {
                    end("no-answer")
                    throw Refused("no-answer")
                }
                changed.await(STEP_MILLIS, TimeUnit.MILLISECONDS)
            }
        }
    }

    // Calls from the helper.

    fun join(uid: Int, code: String?): String = decide {
        shellOnly(uid)
        expire()
        val current = offer ?: throw Refused("no-offer")
        // One attempt per offer, right or wrong.
        if (!matches(current, code)) {
            end("wrong-code")
            throw Refused("wrong-code")
        }
        offer = null
        val id = ByteArray(32).also(random::nextBytes).joinToString("") { "%02x".format(it) }
        session = Secret(digest(id), now(), now() + CONSENT_MILLIS)
        lastSeen = now()
        onDecision("joined")
        id
    }

    /** Waits a short time for work. Null means there is none yet, or no permission yet. */
    fun next(uid: Int, id: String?, waitMillis: Long): Work? = decide {
        val until = now() + waitMillis
        var work: Work? = null
        while (work == null) {
            helperOnly(uid, id)
            work = request?.takeIf { !it.taken }?.let {
                it.taken = true
                onDecision("started")
                it.work
            }
            if (work != null || now() >= until) break
            changed.await(STEP_MILLIS, TimeUnit.MILLISECONDS)
        }
        work
    }

    /** False means the helper must stop this work now. */
    fun wanted(uid: Int, id: String?, number: Int): Boolean = decide {
        helperOnly(uid, id)
        request?.let { it.taken && it.work.number == number && now() < it.ends } ?: false
    }

    fun answer(uid: Int, id: String?, number: Int, text: String?) = decide {
        helperOnly(uid, id)
        val current = request?.takeIf { it.taken && it.work.number == number } ?: throw Refused("not-wanted")
        if (text == null || !current.work.operation.accepts(text)) {
            end("bad-answer")
            throw Refused("bad-answer")
        }
        current.answer = text
        answers = answers.filter { it.operation != current.work.operation } + HelperAnswer(current.work.operation, text)
        changed.signalAll()
    }

    /** The helper says goodbye, so the app need not wait to notice. */
    fun leave(uid: Int, id: String?) = decide {
        helperOnly(uid, id)
        end("lost")
    }

    private fun <T> decide(action: () -> T): T = lock.withLock {
        try {
            action()
        } catch (refused: Refused) {
            onDecision("refused " + refused.reason)
            throw refused
        }
    }

    private fun shellOnly(uid: Int) {
        if (uid != SHELL_UID) throw Refused("not-shell-user")
    }

    private fun helperOnly(uid: Int, id: String?) {
        shellOnly(uid)
        if (!matches(openSession(), id)) throw Refused("no-session")
        lastSeen = now()
    }

    private fun openSession(): Secret {
        expire()
        return session ?: throw Refused(ended?.reason ?: "no-session")
    }

    private fun expire() {
        val time = now()
        val limit = allowed
        if (offer?.let { time >= it.ends } == true) end("code-expired")
        else if (limit != null && time >= limit.last) end("time-up")
        else if (limit == null && session?.let { time >= it.ends } == true) end("consent-expired")
        else if (session != null && time - lastSeen > LOST_MILLIS) end("lost")
    }

    private fun end(reason: String) {
        if (offer == null && session == null) return
        val ran = allowed?.let { minOf(now(), it.last) - it.first } ?: 0
        ended = HelperEnd(reason, ran, answers.size)
        offer = null
        session = null
        allowed = null
        request = null
        changed.signalAll()
    }

    private fun matches(secret: Secret, value: String?) =
        value != null && MessageDigest.isEqual(secret.digest, digest(value))

    private fun digest(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())

    companion object {
        /** Android's ADB shell user. Root (0) and other profiles are refused. */
        const val SHELL_UID = 2000

        /** Without letters and digits that look alike. */
        const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        const val CODE_LENGTH = 8
        const val CODE_MILLIS = 120_000L
        const val CONSENT_MILLIS = 120_000L
        const val SLACK_MILLIS = 15_000L

        /** A helper that is alive asks for work every few seconds. */
        const val LOST_MILLIS = 15_000L
        private const val STEP_MILLIS = 50L
    }
}
