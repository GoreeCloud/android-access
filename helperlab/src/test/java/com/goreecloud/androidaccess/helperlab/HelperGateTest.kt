package com.goreecloud.androidaccess.helperlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread

class HelperGateTest {
    private val clock = AtomicLong()
    private val decisions = CopyOnWriteArrayList<String>()
    private val gate = HelperGate(clock::get, decisions::add)
    private val shell = HelperGate.SHELL_UID

    private fun refused(reason: String, action: () -> Unit) {
        val got = try {
            action()
            "allowed"
        } catch (refused: Refused) {
            refused.reason
        }
        assertEquals(reason, got)
    }

    private fun join() = gate.join(shell, gate.offer(1_000))

    /** Starts [HelperGate.perform] and waits until the helper side can take it. */
    private fun perform(operation: HelperOperation, session: String): Triple<Thread, HelperGate.Work, () -> String?> {
        var result: String? = null
        val asking = thread {
            result = try {
                gate.perform(operation)
            } catch (refused: Refused) {
                "refused " + refused.reason
            }
        }
        var work: HelperGate.Work? = null
        while (work == null) work = gate.next(shell, session, 0)
        return Triple(asking, work) { asking.join(5_000); result }
    }

    @Test fun rightValueFromShellJoinsOnce() {
        val value = gate.offer(1_000)
        val session = gate.join(shell, value)
        assertNotEquals(value, session)
        refused("no-offer") { gate.join(shell, value) }
        assertNull(gate.next(shell, session, 0))
    }

    @Test fun otherUsersAreRefusedAndDoNotUseUpTheOffer() {
        val value = gate.offer(1_000)
        for (uid in listOf(0, 1000, 1999, 2001, 10_123, 1_002_000, -1)) refused("not-shell-user") { gate.join(uid, value) }
        gate.join(shell, value)
    }

    @Test fun otherUsersCannotUseAStolenSession() {
        val session = join()
        refused("not-shell-user") { gate.next(10_123, session, 0) }
        refused("not-shell-user") { gate.wanted(10_123, session, 1) }
        refused("not-shell-user") { gate.answer(10_123, session, 1, "36") }
        assertNull(gate.next(shell, session, 0))
    }

    @Test fun wrongOrMissingValueEndsTheOffer() {
        for (wrong in listOf("0".repeat(64), "", null)) {
            val value = gate.offer(1_000)
            refused("wrong-value") { gate.join(shell, wrong) }
            refused("no-offer") { gate.join(shell, value) }
        }
    }

    @Test fun lateValueIsRefusedAtTheExactLimit() {
        val value = gate.offer(1_000)
        clock.set(1_000)
        refused("expired") { gate.join(shell, value) }
        clock.set(0)
        refused("no-offer") { gate.join(shell, value) }
    }

    @Test fun valuesAreLongAndNeverRepeat() {
        val values = List(200) { gate.offer(1_000) }
        assertTrue(values.all { Regex("[0-9a-f]{64}").matches(it) })
        assertEquals(200, values.toSet().size)
    }

    @Test fun newOfferEndsTheOldOfferAndSession() {
        val old = gate.offer(1_000)
        val value = gate.offer(1_000)
        refused("wrong-value") { gate.join(shell, old) }
        refused("no-offer") { gate.join(shell, value) }
        val session = join()
        gate.offer(1_000)
        refused("replaced") { gate.next(shell, session, 0) }
    }

    @Test fun oldHelperCannotUseANewSession() {
        val old = join()
        val current = join()
        refused("no-session") { gate.next(shell, old, 0) }
        assertNull(gate.next(shell, current, 0))
    }

    @Test fun sessionExpiresForBothSides() {
        val session = join()
        clock.addAndGet(HelperGate.SESSION_MILLIS)
        refused("expired") { gate.next(shell, session, 0) }
        clock.set(0)
        refused("expired") { gate.perform(HelperOperation.ANDROID_LEVEL) }
    }

    @Test fun workIsAnsweredOnce() {
        val session = join()
        val (_, work, result) = perform(HelperOperation.ANDROID_LEVEL, session)
        assertEquals(HelperOperation.ANDROID_LEVEL, work.operation)
        assertTrue(gate.wanted(shell, session, work.number))
        assertFalse(gate.wanted(shell, session, work.number + 1))
        refused("not-wanted") { gate.answer(shell, session, work.number + 1, "36") }
        gate.answer(shell, session, work.number, "36")
        assertEquals("36", result())
        refused("not-wanted") { gate.answer(shell, session, work.number, "37") }
    }

    @Test fun badAnswerEndsTheSession() {
        for (bad in listOf("36; id", "", "3", "360", "36\n", null)) {
            val session = join()
            val (_, work, result) = perform(HelperOperation.ANDROID_LEVEL, session)
            refused("bad-answer") { gate.answer(shell, session, work.number, bad) }
            assertEquals("refused bad-answer", result())
            refused("bad-answer") { gate.next(shell, session, 0) }
        }
    }

    @Test fun cancelStopsWorkButKeepsTheSession() {
        val session = join()
        val (_, work, result) = perform(HelperOperation.WAIT, session)
        gate.cancel()
        assertEquals("refused cancelled", result())
        assertFalse(gate.wanted(shell, session, work.number))
        refused("not-wanted") { gate.answer(shell, session, work.number, "") }
        val (_, again, answer) = perform(HelperOperation.CURRENT_USER, session)
        gate.answer(shell, session, again.number, "0")
        assertEquals("0", answer())
    }

    @Test fun revokeEndsWorkSessionAndOffer() {
        val session = join()
        val (_, work, result) = perform(HelperOperation.WAIT, session)
        gate.revoke()
        assertEquals("refused revoked", result())
        refused("revoked") { gate.wanted(shell, session, work.number) }
        val value = gate.offer(1_000)
        gate.revoke()
        refused("no-offer") { gate.join(shell, value) }
    }

    @Test fun silentHelperEndsTheSession() {
        val session = join()
        val (_, _, result) = perform(HelperOperation.ANDROID_LEVEL, session)
        clock.addAndGet(HelperOperation.ANDROID_LEVEL.limitMillis + HelperGate.SLACK_MILLIS)
        assertEquals("refused timeout", result())
        refused("timeout") { gate.next(shell, session, 0) }
    }

    @Test fun oneOperationAtATime() {
        val session = join()
        val (_, _, result) = perform(HelperOperation.WAIT, session)
        refused("busy") { gate.perform(HelperOperation.ANDROID_LEVEL) }
        gate.revoke()
        assertEquals("refused revoked", result())
    }

    @Test fun nothingWorksWithoutAHelper() {
        refused("no-session") { gate.perform(HelperOperation.ANDROID_LEVEL) }
        refused("no-session") { gate.next(shell, "0".repeat(64), 0) }
        refused("no-offer") { gate.join(shell, "0".repeat(64)) }
    }

    @Test fun decisionsNeverContainValues() {
        val value = gate.offer(1_000)
        val session = gate.join(shell, value)
        refused("no-session") { gate.next(shell, value, 0) }
        assertTrue(decisions.none { value in it || session in it })
    }

    @Test fun commandsAreFixedPaths() {
        for (operation in HelperOperation.entries) {
            assertTrue(operation.command.first().startsWith("/system/bin/"))
            assertFalse(operation.command.first().endsWith("/sh"))
        }
    }
}
