package com.gamepulse.core.notification

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gamepulse.R
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.reminder.PlannedReminder
import com.gamepulse.domain.reminder.ReminderKind
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowNotificationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderSchedulerTest {
    private lateinit var context: Application
    private lateinit var shadowAlarm: ShadowAlarmManager
    private lateinit var prefs: SharedPreferences
    private lateinit var scheduler: ReminderScheduler

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        shadowAlarm = shadowOf(context.getSystemService(AlarmManager::class.java))
        prefs = context.getSharedPreferences("gamepulse_reminders", Context.MODE_PRIVATE)
        scheduler = ReminderScheduler(context)
        NotificationChannels.create(context)
    }

    @Test
    fun unchangedPlanKeepsAlarmsAndPersistsState() {
        val first = Instant.ofEpochMilli(1_000_000)
        val second = Instant.ofEpochMilli(2_000_000)

        scheduler.reschedule(listOf(reminder(1, first), reminder(2, second)))
        scheduler.reschedule(listOf(reminder(1, first), reminder(2, second)))

        assertEquals(listOf(1_000_000L, 2_000_000L), scheduledTimes().sorted())
        assertEquals(
            setOf("1=1000000", "2=2000000"),
            prefs.getStringSet("scheduled_alarms", emptySet())
        )
    }

    @Test
    fun changedTriggerTimeReplacesTheAlarm() {
        scheduler.reschedule(listOf(reminder(1, Instant.ofEpochMilli(1_000_000))))
        scheduler.reschedule(listOf(reminder(1, Instant.ofEpochMilli(5_000_000))))

        assertEquals(listOf(5_000_000L), scheduledTimes())
    }

    @Test
    fun droppedReminderCancelsAlarmAndNotification() {
        val first = Instant.ofEpochMilli(1_000_000)
        val second = Instant.ofEpochMilli(2_000_000)
        scheduler.reschedule(listOf(reminder(1, first), reminder(2, second)))
        postNotification(id = 1)

        scheduler.reschedule(listOf(reminder(2, second)))

        assertEquals(listOf(2_000_000L), scheduledTimes())
        assertNull(notificationManager().getNotification(1))
    }

    @Test
    fun markDeliveredForgetsTheCodeSoItCanBeScheduledAgain() {
        val trigger = Instant.ofEpochMilli(1_000_000)
        scheduler.reschedule(listOf(reminder(1, trigger)))

        scheduler.markDelivered(1)

        assertTrue(prefs.getStringSet("scheduled_alarms", emptySet()).isNullOrEmpty())
        scheduler.reschedule(listOf(reminder(1, trigger)))
        assertEquals(listOf(1_000_000L), scheduledTimes())
    }

    @Test
    fun legacyCodeOnlyStateIsCancelledAndRemoved() {
        scheduler.reschedule(listOf(reminder(7, Instant.ofEpochMilli(1_000_000))))
        prefs.edit()
            .remove("scheduled_alarms")
            .putStringSet("scheduled_codes", setOf("7"))
            .apply()

        scheduler.reschedule(emptyList())

        assertTrue(scheduledTimes().isEmpty())
        assertFalse(prefs.contains("scheduled_codes"))
    }

    private fun reminder(code: Int, at: Instant) = PlannedReminder(
        requestCode = code,
        key = "timer:$code",
        kind = ReminderKind.TIMER_COMPLETE,
        title = "title $code",
        body = "body $code",
        triggerAt = at,
        game = Game.CLASH_OF_CLANS,
        timerId = code.toLong()
    )

    private fun scheduledTimes(): List<Long> = shadowAlarm.scheduledAlarms.map { it.triggerAtTime }

    private fun postNotification(id: Int) {
        val notification = NotificationCompat.Builder(context, NotificationChannels.UPGRADE_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("test")
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun notificationManager(): ShadowNotificationManager =
        shadowOf(context.getSystemService(NotificationManager::class.java))
}
