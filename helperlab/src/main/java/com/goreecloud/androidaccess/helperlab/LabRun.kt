package com.goreecloud.androidaccess.helperlab

import android.app.Activity
import android.app.Instrumentation
import android.os.Build
import android.os.Bundle
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Runs the cases from inside the lab app. tests/helper_lab.py does the part of each step outside it. */
class LabRun : Instrumentation() {
    private val gate = HelperProvider.gate
    private val results = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val outcome = try {
            cases()
            "complete"
        } catch (problem: Exception) {
            "failed: " + (problem.message ?: problem.javaClass.simpleName)
        }
        gate.cancel()
        results.putString("outcome", outcome)
        finish(Activity.RESULT_OK, results)
    }

    private fun cases() {
        val value = gate.offer(120_000)
        step("other-app", value)
        expect("refused not-shell-user")
        pass("other_app_refused")

        step("join", value)
        expect("joined")
        check(gate.perform(HelperOperation.ANDROID_LEVEL) == Build.VERSION.SDK_INT.toString()) { "android level" }
        check(gate.perform(HelperOperation.CURRENT_USER) == "0") { "current user" }
        check(gate.perform(HelperOperation.SHELL_IDENTITY) == "2000") { "shell identity" }
        pass("helper_accepted_and_answers")

        step("refused-no-offer", value)
        expect("refused no-offer")
        check(gate.perform(HelperOperation.ANDROID_LEVEL).isNotEmpty()) { "session after replay" }
        pass("used_value_refused")

        refusedWhileWaiting("cancelled") { gate.cancel() }
        check(gate.perform(HelperOperation.ANDROID_LEVEL).isNotEmpty()) { "session after cancel" }
        step("nothing-running")
        pass("cancel_stops_command_on_device")

        refusedWhileWaiting("revoked") { gate.revoke() }
        step("helper-ended")
        refuses("revoked") { gate.perform(HelperOperation.ANDROID_LEVEL) }
        pass("revoke_stops_command_and_helper")

        val late = gate.offer(1_000)
        Thread.sleep(1_200)
        step("refused-expired", late)
        expect("refused expired")
        pass("expired_value_refused")

        val right = gate.offer(120_000)
        val wrong = (if (right[0] == '0') '1' else '0') + right.drop(1)
        step("refused-wrong-value", wrong)
        expect("refused wrong-value")
        step("refused-no-offer", right)
        expect("refused no-offer")
        pass("wrong_value_ends_the_offer")

        step("join", gate.offer(120_000))
        expect("joined")
        step("kill-helper")
        refuses("timeout") { gate.perform(HelperOperation.ANDROID_LEVEL) }
        refuses("timeout") { gate.perform(HelperOperation.ANDROID_LEVEL) }
        pass("lost_helper_closes_the_session")

        // The lab app stops after this. The host checks that this helper then ends by itself.
        step("join", gate.offer(120_000))
        expect("joined")
        check(gate.perform(HelperOperation.ANDROID_LEVEL).isNotEmpty()) { "session before restart" }
    }

    private fun refusedWhileWaiting(reason: String, stop: () -> Unit) {
        HelperProvider.decisions.clear()
        var refusal: String? = null
        val waiting = thread {
            refusal = try {
                gate.perform(HelperOperation.WAIT)
                "answered"
            } catch (refused: Refused) {
                refused.reason
            }
        }
        expect("started")
        step("command-running")
        stop()
        waiting.join(10_000)
        check(refusal == reason) { "expected $reason, got $refusal" }
    }

    private fun refuses(reason: String, action: () -> Unit) {
        val got = try {
            action()
            "allowed"
        } catch (refused: Refused) {
            refused.reason
        }
        check(got == reason) { "expected $reason, got $got" }
    }

    private var steps = 0

    /** Tells the host what to do. Steps without a value are finished only when the host says so. */
    private fun step(name: String, value: String? = null) {
        HelperProvider.decisions.clear()
        val done = context.getFileStreamPath("done-${++steps}")
        sendStatus(1, Bundle().apply {
            putString("step", name)
            putString("number", steps.toString())
            putString("value", value ?: "none")
        })
        if (value != null) return
        val ends = System.nanoTime() + TimeUnit.SECONDS.toNanos(40)
        while (!done.exists()) {
            check(System.nanoTime() < ends) { "host did not finish $name" }
            Thread.sleep(50)
        }
    }

    private fun expect(decision: String) {
        val ends = System.nanoTime() + TimeUnit.SECONDS.toNanos(40)
        var last = "nothing"
        while (true) {
            val left = ends - System.nanoTime()
            val got = (if (left > 0) HelperProvider.decisions.poll(left, TimeUnit.NANOSECONDS) else null)
                ?: error("expected $decision, got $last")
            if (got == decision) return
            last = got
        }
    }

    private fun pass(name: String) = results.putString(name, "pass")
}
