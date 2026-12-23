package com.goreecloud.androidaccess.helperlab

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** A short fixed reason. It never carries caller input. */
class Refused(val reason: String) : Exception(reason)

/**
 * Decides whether a caller is the helper this app asked for.
 *
 * The user ID must come from Android, never from the caller. Everything is kept in
 * memory, so a restart ends every offer and session.
 */
class HelperGate(
    private val now: () -> Long,
    private val onDecision: (String) -> Unit = {},
    private val random: SecureRandom = SecureRandom(),
) {
    class Work(val number: Int, val operation: HelperOperation)

    private class Secret(val digest: ByteArray, val ends: Long)
    private class Request(val work: Work, val ends: Long) {
        var taken = false
        var answer: String? = null
    }

    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var offer: Secret? = null
    private var session: Secret? = null
    private var request: Request? = null
    private var ended = "no-session"
    private var count = 0

    /** Creates a one-time value for one helper. Ends any earlier offer or session. */
    fun offer(lifetimeMillis: Long): String = lock.withLock {
        end("replaced")
        val value = secret()
        offer = Secret(digest(value), now() + lifetimeMillis)
        value
    }

    /** Ends the session and any open offer now, including work in progress. */
    fun revoke() = lock.withLock { end("revoked") }

    /** Stops the current work. The session stays open. */
    fun cancel() = lock.withLock {
        request = null
        changed.signalAll()
    }

    /** Asks the helper for one fixed operation and waits for a valid answer. */
    fun perform(operation: HelperOperation): String = lock.withLock {
        openSession()
        if (request != null) throw Refused("busy")
        val mine = Request(Work(++count, operation), now() + operation.limitMillis + SLACK_MILLIS)
        request = mine
        changed.signalAll()
        while (true) {
            mine.answer?.let {
                request = null
                return it
            }
            openSession()
            if (request !== mine) throw Refused("cancelled")
            if (now() >= mine.ends) {
                end("timeout")
                throw Refused("timeout")
            }
            changed.await(STEP_MILLIS, TimeUnit.MILLISECONDS)
        }
        @Suppress("UNREACHABLE_CODE") ""
    }

    // Calls from the helper.

    fun join(uid: Int, value: String?): String = decide {
        shellOnly(uid)
        val current = offer ?: throw Refused("no-offer")
        // One attempt per offer, right or wrong.
        offer = null
        if (now() >= current.ends) throw Refused("expired")
        if (!matches(current, value)) throw Refused("wrong-value")
        val id = secret()
        session = Secret(digest(id), now() + SESSION_MILLIS)
        onDecision("joined")
        id
    }

    /** Waits a short time for work. Null means there is none yet. */
    fun next(uid: Int, id: String?, waitMillis: Long): Work? = decide {
        val until = now() + waitMillis
        while (true) {
            helperOnly(uid, id)
            request?.takeIf { !it.taken }?.let {
                it.taken = true
                onDecision("started")
                return@decide it.work
            }
            if (now() >= until) return@decide null
            changed.await(STEP_MILLIS, TimeUnit.MILLISECONDS)
        }
        @Suppress("UNREACHABLE_CODE") null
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
        changed.signalAll()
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
    }

    private fun openSession(): Secret {
        val current = session ?: throw Refused(ended)
        if (now() >= current.ends) {
            end("expired")
            throw Refused("expired")
        }
        return current
    }

    private fun end(reason: String) {
        if (session != null) ended = reason
        offer = null
        session = null
        request = null
        changed.signalAll()
    }

    private fun matches(secret: Secret, value: String?) =
        value != null && MessageDigest.isEqual(secret.digest, digest(value))

    private fun digest(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())

    private fun secret() = ByteArray(32).also(random::nextBytes).joinToString("") { "%02x".format(it) }

    companion object {
        /** Android's ADB shell user. Root (0) and other profiles are refused. */
        const val SHELL_UID = 2000
        const val SESSION_MILLIS = 600_000L
        const val SLACK_MILLIS = 15_000L
        private const val STEP_MILLIS = 50L
    }
}
