package com.goreecloud.androidaccess.helper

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
    private val read = HelperOperation.ANDROID_VERSION

    private fun refused(reason: String, action: () -> Unit) {
        val got = try {
            action()
            "allowed"
        } catch (refused: Refused) {
            refused.reason
        }
        assertEquals(reason, got)
    }

    private fun join() = gate.join(shell, gate.offer())
    private fun joinAllowed(lifetime: Long = 600_000) = join().also { gate.allow(lifetime) }
    private fun ended() = gate.status().ended

    /** Starts [HelperGate.perform] and waits until the helper side can take it. */
    private fun perform(operation: HelperOperation, session: String): Pair<HelperGate.Work, () -> String?> {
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
        return work to { asking.join(5_000); result }
    }

    @Test fun rightCodeFromShellJoinsOnce() {
        val code = gate.offer()
        assertEquals(HelperPhase.OFFERED, gate.status().phase)
        val session = gate.join(shell, code)
        assertNotEquals(code, session)
        assertEquals(HelperPhase.WAITING, gate.status().phase)
        refused("no-offer") { gate.join(shell, code) }
        assertNull(gate.next(shell, session, 0))
    }

    @Test fun nothingHappensBeforeThePersonAllowsIt() {
        val session = join()
        refused("not-allowed") { gate.perform(read) }
        assertNull(gate.next(shell, session, 0))
        assertEquals(HelperPhase.WAITING, gate.status().phase)
        gate.allow(600_000)
        assertEquals(HelperPhase.RUNNING, gate.status().phase)
    }

    @Test fun allowNeedsAWaitingHelper() {
        refused("no-session") { gate.allow(1_000) }
        gate.offer()
        refused("no-session") { gate.allow(1_000) }
        joinAllowed()
        refused("no-session") { gate.allow(4_000_000) }
        assertEquals(600_000, gate.status().lifetimeMillis)
    }

    @Test fun denyingEndsTheHelper() {
        val session = join()
        gate.stop("denied")
        refused("denied") { gate.next(shell, session, 0) }
        refused("denied") { gate.allow(1_000) }
        assertEquals(HelperEnd("denied", 0, 0), ended())
    }

    @Test fun silenceIsNotConsent() {
        val session = join()
        repeat(12) {
            clock.addAndGet(10_000)
            if (it < 11) gate.next(shell, session, 0)
        }
        assertEquals(HelperPhase.IDLE, gate.status().phase)
        assertEquals("consent-expired", ended()?.reason)
        refused("consent-expired") { gate.allow(1_000) }
    }

    @Test fun otherUsersAreRefusedAndDoNotUseUpTheOffer() {
        val code = gate.offer()
        for (uid in listOf(0, 1000, 1999, 2001, 10_123, 1_002_000, -1)) refused("not-shell-user") { gate.join(uid, code) }
        gate.join(shell, code)
    }

    @Test fun otherUsersCannotUseAStolenSession() {
        val session = joinAllowed()
        refused("not-shell-user") { gate.next(10_123, session, 0) }
        refused("not-shell-user") { gate.wanted(10_123, session, 1) }
        refused("not-shell-user") { gate.answer(10_123, session, 1, "16") }
        assertNull(gate.next(shell, session, 0))
    }

    @Test fun wrongOrMissingCodeEndsTheOffer() {
        for (wrong in listOf("AAAAAAAA", "", null)) {
            val code = gate.offer()
            refused("wrong-code") { gate.join(shell, wrong) }
            assertEquals("wrong-code", ended()?.reason)
            refused("no-offer") { gate.join(shell, code) }
        }
    }

    @Test fun lateCodeIsRefusedAtTheExactLimit() {
        val code = gate.offer()
        clock.set(HelperGate.CODE_MILLIS - 1)
        assertEquals(HelperPhase.OFFERED, gate.status().phase)
        clock.set(HelperGate.CODE_MILLIS)
        refused("no-offer") { gate.join(shell, code) }
        assertEquals("code-expired", ended()?.reason)
    }

    @Test fun codesAreReadableAndDoNotRepeat() {
        val codes = List(500) { gate.offer() }
        assertTrue(codes.all { code -> code.length == 8 && code.all { it in HelperGate.ALPHABET } })
        assertTrue(HelperGate.ALPHABET.none { it in "01ILO" })
        assertEquals(500, codes.toSet().size)
        assertEquals(HelperGate.ALPHABET.length, codes.joinToString("").toSet().size)
    }

    @Test fun newOfferEndsTheOldOfferAndSession() {
        val old = gate.offer()
        val code = gate.offer()
        assertNull(ended())
        refused("wrong-code") { gate.join(shell, old) }
        refused("no-offer") { gate.join(shell, code) }
        val session = joinAllowed()
        gate.offer()
        refused("no-session") { gate.next(shell, session, 0) }
    }

    @Test fun oldHelperCannotUseANewSession() {
        val old = join()
        val current = join()
        refused("no-session") { gate.next(shell, old, 0) }
        assertNull(gate.next(shell, current, 0))
    }

    @Test fun timeEndsTheSessionForBothSides() {
        val session = joinAllowed(20_000)
        clock.addAndGet(10_000)
        gate.next(shell, session, 0)
        assertEquals(10_000, gate.status().leftMillis)
        clock.addAndGet(10_000)
        refused("time-up") { gate.next(shell, session, 0) }
        refused("time-up") { gate.perform(read) }
        assertEquals(HelperEnd("time-up", 20_000, 0), ended())
        clock.set(0)
        refused("time-up") { gate.next(shell, session, 0) }
    }

    @Test fun silentHelperIsNoticedWithoutAsking() {
        joinAllowed()
        clock.addAndGet(HelperGate.LOST_MILLIS)
        assertEquals(HelperPhase.RUNNING, gate.status().phase)
        clock.addAndGet(1)
        assertEquals(HelperPhase.IDLE, gate.status().phase)
        assertEquals("lost", ended()?.reason)
    }

    @Test fun helperCanLeaveButOnlyItsOwnSession() {
        val old = join()
        val session = joinAllowed()
        refused("no-session") { gate.leave(shell, old) }
        refused("not-shell-user") { gate.leave(10_123, session) }
        assertEquals(HelperPhase.RUNNING, gate.status().phase)
        gate.leave(shell, session)
        assertEquals("lost", ended()?.reason)
        refused("lost") { gate.next(shell, session, 0) }
    }

    @Test fun workIsAnsweredOnceAndKept() {
        val session = joinAllowed()
        val (work, result) = perform(read, session)
        assertEquals(read, work.operation)
        assertTrue(gate.wanted(shell, session, work.number))
        assertFalse(gate.wanted(shell, session, work.number + 1))
        refused("not-wanted") { gate.answer(shell, session, work.number + 1, "16") }
        gate.answer(shell, session, work.number, "16")
        assertEquals("16", result())
        refused("not-wanted") { gate.answer(shell, session, work.number, "17") }
        assertEquals(listOf(HelperAnswer(read, "16")), gate.status().answers)
        gate.stop()
        assertEquals(1, ended()?.answers)
    }

    @Test fun badAnswerEndsTheSession() {
        for (bad in listOf("16; id", "", "x", "160", "16\n", "1.2.3.4", null)) {
            val session = joinAllowed()
            val (work, result) = perform(read, session)
            refused("bad-answer") { gate.answer(shell, session, work.number, bad) }
            assertEquals("refused bad-answer", result())
            refused("bad-answer") { gate.next(shell, session, 0) }
            assertTrue(gate.status().answers.isEmpty())
        }
    }

    @Test fun cancelStopsWorkButKeepsTheSession() {
        val session = joinAllowed()
        val (work, result) = perform(read, session)
        gate.cancel()
        assertEquals("refused cancelled", result())
        assertFalse(gate.wanted(shell, session, work.number))
        refused("not-wanted") { gate.answer(shell, session, work.number, "16") }
        val (again, answer) = perform(HelperOperation.ACTIVE_USER, session)
        gate.answer(shell, session, again.number, "0")
        assertEquals("0", answer())
    }

    @Test fun stopEndsWorkSessionAndOffer() {
        val session = joinAllowed()
        clock.addAndGet(4_000)
        val (work, result) = perform(read, session)
        gate.stop()
        assertEquals("refused stopped", result())
        refused("stopped") { gate.wanted(shell, session, work.number) }
        assertEquals(HelperEnd("stopped", 4_000, 0), ended())
        gate.stop("again")
        assertEquals("stopped", ended()?.reason)
        val code = gate.offer()
        gate.stop()
        refused("no-offer") { gate.join(shell, code) }
    }

    @Test fun oneOperationAtATime() {
        val session = joinAllowed()
        val (_, result) = perform(read, session)
        refused("busy") { gate.perform(HelperOperation.ACTIVE_USER) }
        gate.stop()
        assertEquals("refused stopped", result())
    }

    @Test fun nothingWorksWithoutAHelper() {
        refused("no-session") { gate.perform(read) }
        refused("no-session") { gate.next(shell, "0".repeat(64), 0) }
        refused("no-offer") { gate.join(shell, "AAAAAAAA") }
        assertNull(ended())
    }

    @Test fun decisionsNeverContainSecrets() {
        val code = gate.offer()
        val session = gate.join(shell, code)
        refused("no-session") { gate.next(shell, code, 0) }
        assertTrue(decisions.none { code in it || session in it })
    }

    @Test fun commandsAreFixedPaths() {
        for (operation in HelperOperation.entries) {
            assertTrue(operation.command.first().startsWith("/system/bin/"))
            assertFalse(operation.command.first().endsWith("/sh"))
        }
    }
}
