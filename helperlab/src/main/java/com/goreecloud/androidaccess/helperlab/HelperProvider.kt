package com.goreecloud.androidaccess.helperlab

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.SystemClock
import java.util.concurrent.LinkedBlockingQueue

/** The only way in. It passes on the caller's user ID exactly as Android reports it. */
class HelperProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val uid = Binder.getCallingUidOrThrow()
        val number = extras?.getString("number")?.toIntOrNull() ?: 0
        val reply = Bundle()
        try {
            when (method) {
                "join" -> reply.putString("session", gate.join(uid, arg))
                "next" -> gate.next(uid, arg, POLL_MILLIS)?.let {
                    reply.putString("operation", it.operation.name)
                    reply.putString("number", it.number.toString())
                }
                "wanted" -> reply.putString("wanted", gate.wanted(uid, arg, number).toString())
                "answer" -> gate.answer(uid, arg, number, extras?.getString("text") ?: "")
                else -> throw Refused("unknown-method")
            }
            reply.putString("state", "ok")
        } catch (refused: Refused) {
            reply.putString("state", "refused")
            reply.putString("reason", refused.reason)
        }
        return reply
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?) = null
    override fun getType(uri: Uri) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0

    companion object {
        private const val POLL_MILLIS = 3_000L

        /** What the gate decided, for the test run to wait on. */
        val decisions = LinkedBlockingQueue<String>()
        val gate = HelperGate(SystemClock::elapsedRealtime, decisions::add)
    }
}
