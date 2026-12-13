package com.gamepulse.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.gamepulse.domain.reminder.PlannedReminder

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun reschedule(reminders: List<PlannedReminder>) {
        scheduledCodes().forEach(::cancel)
        prefs.edit()
            .putStringSet(KEY_SCHEDULED, reminders.map { it.requestCode.toString() }.toSet())
            .apply()
        reminders.forEach(::schedule)
    }

    fun markDelivered(requestCode: Int) {
        prefs.edit()
            .putStringSet(KEY_SCHEDULED, scheduledCodes().minus(requestCode).map { it.toString() }.toSet())
            .apply()
    }

    private fun schedule(reminder: PlannedReminder) {
        val intent = reminderIntent(reminder.requestCode)
            .putExtra(EXTRA_TITLE, reminder.title)
            .putExtra(EXTRA_BODY, reminder.body)
            .putExtra(EXTRA_KIND, reminder.kind.name)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            reminder.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = reminder.triggerAt.toEpochMilli()
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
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

    private fun scheduledCodes(): Set<Int> =
        prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    companion object {
        const val ACTION_REMIND = "com.gamepulse.action.REMIND"
        const val EXTRA_REQUEST_CODE = "request_code"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_KIND = "kind"
        private const val PREFS = "gamepulse_reminders"
        private const val KEY_SCHEDULED = "scheduled_codes"
    }
}
