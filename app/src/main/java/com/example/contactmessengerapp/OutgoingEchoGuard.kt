package com.example.contactmessengerapp

import kotlin.math.abs
import android.util.Log

object OutgoingEchoGuard {
    private data class Pending(val phoneRaw: String, val contentNorm: String, val ts: Long)
    private val lock = Any()
    private val pending = ArrayDeque<Pending>()

    private const val MATCH_WINDOW_MS = 30_000L
    private const val TTL_MS = 120_000L

    fun addPending(phone: String, content: String, ts: Long) {
        val normContent = normalizeContent(content)
        synchronized(lock) {
            pending.addLast(Pending(phone, normContent, ts))
            cleanupLocked(ts)
        }
    }

    fun isEchoAndConsume(phone: String, content: String, now: Long): Boolean {
        val normContent = normalizeContent(content)
        val normPhone = MyApp.normalizePhone(phone)

        synchronized(lock) {
            val it = pending.iterator()
            while (it.hasNext()) {
                val p = it.next()
                val sameNumber = MyApp.normalizePhone(p.phoneRaw) == normPhone
                val sameContent = p.contentNorm == normContent
                val withinWindow = abs(now - p.ts) <= MATCH_WINDOW_MS

                Log.d(
                    "MSG_TRACE",
                    "🔍 Echo check → numberMatch=$sameNumber | contentMatch=$sameContent | timeDiff=${abs(now - p.ts)}"
                )

                if (now - p.ts > TTL_MS) {
                    it.remove()
                    continue
                }

                if (sameNumber && sameContent && withinWindow) {
                    it.remove()
                    return true
                }
            }
            return false
        }
    }

    private fun normalizeContent(s: String): String =
        s.trim().replace(Regex("\\s+"), " ")

    private fun cleanupLocked(now: Long) {
        while (pending.isNotEmpty() && now - pending.first().ts > TTL_MS) {
            pending.removeFirst()
        }
    }
}
