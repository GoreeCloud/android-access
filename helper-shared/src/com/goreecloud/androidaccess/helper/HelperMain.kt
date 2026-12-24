package com.goreecloud.androidaccess.helper

import android.system.Os
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * The helper. ADB starts it as the shell user, outside any app.
 *
 * It reads the one-time code from its input, asks the app what to do and runs only
 * [HelperOperation] entries. It reaches the app through Android's own `content` command,
 * so it needs no hidden Android interface.
 */
object HelperMain {
    private const val URI = "content://" + HelperHost.AUTHORITY
    private const val MAX_BYTES = 4096

    @JvmStatic
    fun main(args: Array<String>) {
        val result = try {
            run()
        } catch (stopped: Refused) {
            stopped.reason
        }
        println("HELPER ended $result")
        exitProcess(0)
    }

    private fun run(): String {
        if (Os.getuid() != HelperGate.SHELL_UID) return "not-shell-user"
        val code = readlnOrNull().orEmpty().uppercase().filterNot { it == ' ' || it == '-' }
        if (code.length != HelperGate.CODE_LENGTH || code.any { it !in HelperGate.ALPHABET }) return "not-a-code"
        val session = ask("join", code)["session"] ?: return "no-session"
        println("HELPER joined")
        leaveWithTheComputer(session)
        while (true) {
            val work = ask("next", session)
            val operation = HelperOperation.entries.find { it.name == work["operation"] } ?: continue
            val number = work["number"] ?: return "bad-reply"
            val text = perform(operation, session, number)
            if (text == null) println("HELPER stopped ${operation.name}")
            else ask("answer", session, "number:s:$number", "text:s:$text")
        }
    }

    /** The input closes when the computer's command ends or its cable is pulled. Then this helper must not stay. */
    private fun leaveWithTheComputer(session: String) = thread(isDaemon = true) {
        runCatching { while (System.`in`.read() >= 0) Unit }
        working?.destroyForcibly()
        runCatching { ask("leave", session) }
        Runtime.getRuntime().halt(0)
    }

    @Volatile private var working: Process? = null

    /** Null means the work was stopped, and its process with it. */
    private fun perform(operation: HelperOperation, session: String, number: String): String? {
        val ends = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(operation.limitMillis)
        val child = start(operation.command).also { working = it }
        try {
            val output = collect(child.inputStream)
            while (!child.waitFor(300, TimeUnit.MILLISECONDS)) {
                if (System.nanoTime() >= ends) return null
                if (ask("wanted", session, "number:s:$number")["wanted"] != "true") return null
            }
            return if (child.exitValue() == 0) output() else null
        } finally {
            child.destroyForcibly()
            child.waitFor()
        }
    }

    private fun ask(method: String, arg: String, vararg extras: String): Map<String, String> {
        val command = mutableListOf("/system/bin/content", "call", "--uri", URI, "--method", method, "--arg", arg)
        extras.forEach { command += listOf("--extra", it) }
        val child = start(command)
        try {
            val output = collect(child.inputStream)
            if (!child.waitFor(20, TimeUnit.SECONDS)) throw Refused("app-unreachable")
            val fields = Regex("Result: Bundle\\[\\{(.*)\\}]").matchEntire(output()) ?: throw Refused("app-unreachable")
            val reply = fields.groupValues[1].split(", ").filter { '=' in it }
                .associate { it.substringBefore('=') to it.substringAfter('=') }
            if (reply["state"] != "ok") throw Refused("refused " + (reply["reason"] ?: "unknown"))
            return reply
        } finally {
            child.destroyForcibly()
        }
    }

    private fun start(command: List<String>): Process = ProcessBuilder(command).redirectErrorStream(true)
        .apply { environment().remove("CLASSPATH") }.start().also { it.outputStream.close() }

    /** Reads at most [MAX_BYTES], then hands back the trimmed text. */
    private fun collect(input: InputStream): () -> String {
        val bytes = ByteArray(MAX_BYTES)
        var size = 0
        val reader = thread(isDaemon = true) {
            runCatching {
                while (size < MAX_BYTES) {
                    val read = input.read(bytes, size, MAX_BYTES - size)
                    if (read < 0) break
                    size += read
                }
            }
        }
        return {
            reader.join(2_000)
            String(bytes, 0, size).trim()
        }
    }
}
