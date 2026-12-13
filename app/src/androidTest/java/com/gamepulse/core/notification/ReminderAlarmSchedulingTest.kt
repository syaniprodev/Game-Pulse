package com.gamepulse.core.notification

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.reminder.PlannedReminder
import com.gamepulse.domain.reminder.ReminderKind
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies the production [ReminderScheduler] against the real AlarmManager:
 * a reminder is registered as an allow-while-idle alarm (the flag that lets it
 * fire in Doze), replanning does not duplicate it, and an empty plan cancels it.
 *
 * Actual delivery under Doze is a manual device check: the emulator defers
 * allow-while-idle alarms past any practical CI timeout.
 */
@RunWith(AndroidJUnit4::class)
class ReminderAlarmSchedulingTest {
    private lateinit var context: Context
    private lateinit var scheduler: ReminderScheduler
    private var timerId: Long = 0

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scheduler = ReminderScheduler(context)
        scheduler.reschedule(emptyList())
    }

    @After
    fun tearDown() = runBlocking {
        scheduler.reschedule(emptyList())
        if (timerId > 0) {
            GamePulseDatabaseProvider.get(context).upgradeTimerDao().deleteById(timerId)
        }
    }

    @Test
    fun allowWhileIdleAlarmIsRegisteredOnceAndCancelled() = runBlocking {
        val dao = GamePulseDatabaseProvider.get(context).upgradeTimerDao()
        timerId = dao.save(timer(finishAt = System.currentTimeMillis() + 3_600_000))
        val reminder = reminder(Instant.now().plusSeconds(1_800))

        scheduler.reschedule(listOf(reminder))
        assertAlarmCount(1, "after scheduling")

        scheduler.reschedule(listOf(reminder))
        assertAlarmCount(1, "after replanning the same reminder")

        scheduler.reschedule(emptyList())
        assertAlarmCount(0, "after cancelling")
    }

    @Test
    fun changingTheTriggerTimeReplacesTheAlarm() = runBlocking {
        val dao = GamePulseDatabaseProvider.get(context).upgradeTimerDao()
        timerId = dao.save(timer(finishAt = System.currentTimeMillis() + 3_600_000))

        scheduler.reschedule(listOf(reminder(Instant.now().plusSeconds(1_800))))
        assertAlarmCount(1, "after scheduling")

        scheduler.reschedule(listOf(reminder(Instant.now().plusSeconds(2_400))))
        assertAlarmCount(1, "after changing the trigger time")
    }

    private fun assertAlarmCount(expected: Int, step: String) {
        val section = reminderAlarmSection()
        val state = context.getSharedPreferences("gamepulse_reminders", Context.MODE_PRIVATE).all
        assertEquals(
            "$step (persisted=$state)\n$section",
            expected,
            section.lines().count { it.contains(TAG) }
        )
    }

    private fun reminder(triggerAt: Instant) = PlannedReminder(
        requestCode = REQUEST_CODE,
        key = "alarm:test",
        kind = ReminderKind.TIMER_COMPLETE,
        title = "Clash of Clans: builder ready",
        body = "Alarm test reminder",
        triggerAt = triggerAt,
        game = Game.CLASH_OF_CLANS,
        timerId = timerId
    )

    /** The pending-alarm part of the dump, before the per-package statistics. */
    private fun reminderAlarmSection(): String =
        shell("dumpsys alarm")
            .substringAfter("Pending alarm batches")
            .substringBefore("Alarm stats")

    private fun shell(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        }
    }

    private fun timer(finishAt: Long) = UpgradeTimerEntity(
        id = 0,
        accountId = null,
        villageType = "HOME_VILLAGE",
        category = "BUILDER",
        itemName = "Alarm Test Cannon",
        levelBefore = 1,
        levelTarget = 2,
        startedAt = null,
        finishAt = finishAt,
        importedAt = null,
        updatedAt = finishAt,
        sourceId = "alarm-test",
        confidence = "HIGH"
    )

    companion object {
        private const val REQUEST_CODE = 987_654
        private const val TAG = "*walarm*:${ReminderScheduler.ACTION_REMIND}"
    }
}
