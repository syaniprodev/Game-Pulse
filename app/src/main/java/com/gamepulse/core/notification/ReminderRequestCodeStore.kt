package com.gamepulse.core.notification

import android.content.Context
import com.gamepulse.domain.reminder.RequestCodeAllocator

/**
 * Persistent key-to-request-code map. Sequential allocation avoids the silent
 * reminder loss a 32-bit hash collision would cause, and persisting it keeps
 * PendingIntent identity stable across process restarts and replans.
 */
class ReminderRequestCodeStore(context: Context) : RequestCodeAllocator {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun codeFor(key: String): Int = synchronized(LOCK) {
        val stored = prefs.getInt(KEY_PREFIX + key, 0)
        if (stored > 0) {
            stored
        } else {
            val code = prefs.getInt(KEY_NEXT, 1)
            check(code > 0 && code < Int.MAX_VALUE) { "request code space exhausted" }
            prefs.edit()
                .putInt(KEY_PREFIX + key, code)
                .putInt(KEY_NEXT, code + 1)
                .apply()
            code
        }
    }

    companion object {
        private const val PREFS = "gamepulse_reminder_codes"
        private const val KEY_PREFIX = "code:"
        private const val KEY_NEXT = "next"
        private val LOCK = Any()
    }
}
