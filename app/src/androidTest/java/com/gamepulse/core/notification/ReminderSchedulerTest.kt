package com.gamepulse.core.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.reminder.PlannedReminder
import com.gamepulse.domain.reminder.ReminderKind
import java.time.Instant
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real AlarmManager on a device or emulator. Trigger times are
 * far in the future so no alarm fires during the run; request codes are unique
 * per test and cleaned up afterwards.
 */
@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {
    private lateinit var context: Context
    private lateinit var scheduler: ReminderScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scheduler = ReminderScheduler(context)
        scheduler.reschedule(emptyList())
    }

    @After
    fun tearDown() {
        scheduler.reschedule(emptyList())
    }

    private fun reminder(code: Int, triggerAt: Instant = Instant.now().plusSeconds(3600)) =
        PlannedReminder(
            requestCode = code,
            key = "test:$code",
            kind = ReminderKind.TIMER_COMPLETE,
            title = "Test $code",
            body = "Body $code",
            triggerAt = triggerAt,
            game = Game.CLASH_OF_CLANS,
            timerId = code.toLong()
        )

    private fun pendingAlarm(code: Int): PendingIntent? = PendingIntent.getBroadcast(
        context,
        code,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderScheduler.ACTION_REMIND),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )

    private fun cancelLeftover(code: Int) {
        pendingAlarm(code)?.let { pending ->
            context.getSystemService(AlarmManager::class.java).cancel(pending)
            pending.cancel()
        }
    }

    @Test
    fun rescheduleSchedulesEveryReminder() {
        scheduler.reschedule(listOf(reminder(1_000_001), reminder(1_000_002)))

        assertNotNull(pendingAlarm(1_000_001))
        assertNotNull(pendingAlarm(1_000_002))
    }

    @Test
    fun persistedStateLetsANewInstanceCancelOldAlarms() {
        scheduler.reschedule(listOf(reminder(1_000_003)))
        assertNotNull(pendingAlarm(1_000_003))

        ReminderScheduler(context).reschedule(emptyList())

        assertNull(pendingAlarm(1_000_003))
    }

    @Test
    fun droppedReminderIsCancelledAndKeptReminderSurvives() {
        scheduler.reschedule(listOf(reminder(1_000_004), reminder(1_000_005)))

        scheduler.reschedule(listOf(reminder(1_000_005)))

        assertNull(pendingAlarm(1_000_004))
        assertNotNull(pendingAlarm(1_000_005))
    }

    @Test
    fun changedTriggerTimeKeepsExactlyOneAlarm() {
        scheduler.reschedule(listOf(reminder(1_000_006, Instant.now().plusSeconds(1800))))

        scheduler.reschedule(listOf(reminder(1_000_006, Instant.now().plusSeconds(7200))))

        assertNotNull(pendingAlarm(1_000_006))
    }

    @Test
    fun deliveredReminderIsForgottenByPersistedState() {
        scheduler.reschedule(listOf(reminder(1_000_007)))
        scheduler.markDelivered(1_000_007)

        ReminderScheduler(context).reschedule(emptyList())

        // Still pending: markDelivered removed it from the tracked plan, so the
        // next diff no longer cancels it. The system alarm fires or is cleaned up here.
        assertNotNull(pendingAlarm(1_000_007))
        cancelLeftover(1_000_007)
    }
}
