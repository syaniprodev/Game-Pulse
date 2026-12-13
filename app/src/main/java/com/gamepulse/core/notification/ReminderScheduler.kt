package com.gamepulse.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.gamepulse.domain.reminder.PlannedReminder

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val notificationManager = NotificationManagerCompat.from(appContext)

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /**
     * Applies the plan as a diff: alarms whose trigger time is unchanged keep
     * running, changed or dropped alarms are cancelled, and only new or changed
     * reminders are scheduled. The persisted state is written last, so a crash
     * midway leaves the previous state to be reconciled by the next call.
     */
    fun reschedule(reminders: List<PlannedReminder>) {
        synchronized(LOCK) {
            val desired = reminders.associate { it.requestCode to it.triggerAt.toEpochMilli() }
            val current = scheduled()
            current.forEach { (code, triggerAt) ->
                if (desired[code] != triggerAt) cancel(code)
            }
            reminders.forEach { reminder ->
                if (current[reminder.requestCode] != desired.getValue(reminder.requestCode)) {
                    schedule(reminder)
                }
            }
            (current.keys - desired.keys).forEach(notificationManager::cancel)
            persist(desired)
        }
    }

    fun markDelivered(requestCode: Int) {
        synchronized(LOCK) {
            val current = scheduled()
            if (requestCode in current) persist(current - requestCode)
        }
    }

    private fun schedule(reminder: PlannedReminder) {
        val intent = reminderIntent(reminder.requestCode)
            .putExtra(EXTRA_TITLE, reminder.title)
            .putExtra(EXTRA_BODY, reminder.body)
            .putExtra(EXTRA_KIND, reminder.kind.name)
            .putExtra(EXTRA_GAME, reminder.game.name)
            .putExtra(EXTRA_RESOURCE_TYPE, reminder.resourceType?.name)
            .putExtra(EXTRA_THRESHOLD_PERCENT, reminder.thresholdPercent ?: -1)
            .putExtra(EXTRA_TIMER_ID, reminder.timerId ?: -1L)
            .putExtra(EXTRA_TRIGGER_AT, reminder.triggerAt.toEpochMilli())
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            reminder.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = reminder.triggerAt.toEpochMilli()
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun cancel(requestCode: Int) {
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            reminderIntent(requestCode),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun reminderIntent(requestCode: Int): Intent =
        Intent(appContext, ReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .putExtra(EXTRA_REQUEST_CODE, requestCode)

    private fun scheduled(): Map<Int, Long> {
        migrateLegacyCodes()
        return prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty()
            .mapNotNull { entry ->
                val code = entry.substringBefore('=').toIntOrNull() ?: return@mapNotNull null
                val triggerAt = entry.substringAfter('=', "").toLongOrNull() ?: return@mapNotNull null
                code to triggerAt
            }
            .toMap()
    }

    /** Alarms scheduled by the previous code-only format cannot be diffed, so cancel them once. */
    private fun migrateLegacyCodes() {
        val legacy = prefs.getStringSet(KEY_LEGACY_SCHEDULED, null) ?: return
        legacy.mapNotNull { it.toIntOrNull() }.forEach(::cancel)
        prefs.edit().remove(KEY_LEGACY_SCHEDULED).apply()
    }

    private fun persist(state: Map<Int, Long>) {
        prefs.edit()
            .putStringSet(KEY_SCHEDULED, state.map { "${it.key}=${it.value}" }.toSet())
            .apply()
    }

    companion object {
        const val ACTION_REMIND = "com.gamepulse.action.REMIND"
        const val EXTRA_REQUEST_CODE = "request_code"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_KIND = "kind"
        const val EXTRA_GAME = "game"
        const val EXTRA_RESOURCE_TYPE = "resource_type"
        const val EXTRA_THRESHOLD_PERCENT = "threshold_percent"
        const val EXTRA_TIMER_ID = "timer_id"
        const val EXTRA_TRIGGER_AT = "trigger_at"
        private const val PREFS = "gamepulse_reminders"
        private const val KEY_SCHEDULED = "scheduled_alarms"
        private const val KEY_LEGACY_SCHEDULED = "scheduled_codes"
        private val LOCK = Any()
    }
}
