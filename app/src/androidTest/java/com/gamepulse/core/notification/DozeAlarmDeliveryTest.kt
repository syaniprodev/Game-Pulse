package com.gamepulse.core.notification

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that a scheduled reminder is still delivered while the device is in
 * Doze, the state Android enters to save battery. Uses the production
 * [ReminderScheduler] and [ReminderReceiver] path, with Doze forced through
 * shell commands (the emulator is normally "charging", which would prevent it).
 */
@RunWith(AndroidJUnit4::class)
class DozeAlarmDeliveryTest {
    private lateinit var context: Context
    private lateinit var scheduler: ReminderScheduler
    private var timerId: Long = 0

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scheduler = ReminderScheduler(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
        }
        shell("appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow")
        shell("am set-standby-bucket ${context.packageName} active")
        exitDoze()
        NotificationManagerCompat.from(context).cancelAll()
    }

    @After
    fun tearDown() = runBlocking {
        exitDoze()
        scheduler.reschedule(emptyList())
        NotificationManagerCompat.from(context).cancelAll()
        if (timerId > 0) {
            GamePulseDatabaseProvider.get(context).upgradeTimerDao().deleteById(timerId)
        }
    }

    @Test
    fun timerReminderIsDeliveredWhileDeviceIsIdle() = runBlocking {
        assertTrue(
            "Exact alarms unavailable: ${shell("appops get ${context.packageName} SCHEDULE_EXACT_ALARM")}",
            scheduler.canScheduleExactAlarms()
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            assertEquals(
                PackageManager.PERMISSION_GRANTED,
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            )
        }
        val dao = GamePulseDatabaseProvider.get(context).upgradeTimerDao()
        timerId = dao.save(timer(finishAt = System.currentTimeMillis() - 60_000))
        scheduler.reschedule(
            listOf(
                PlannedReminder(
                    requestCode = REQUEST_CODE,
                    key = "doze:test",
                    kind = ReminderKind.TIMER_COMPLETE,
                    title = "Clash of Clans: builder ready",
                    body = "Doze test reminder",
                    triggerAt = Instant.now().plusSeconds(10),
                    game = Game.CLASH_OF_CLANS,
                    timerId = timerId
                )
            )
        )

        enterDoze()

        if (!waitForNotification(REQUEST_CODE, timeoutMs = 90_000)) {
            val alarms = shell("dumpsys alarm").lines()
                .filter { it.contains(context.packageName) }
                .joinToString("\n")
            fail("Reminder was not posted while the device was idle. Alarms:\n$alarms")
        }
    }

    private fun enterDoze() {
        shell("dumpsys battery unplug")
        shell("settings put global device_idle_constants $DOZE_CONSTANTS")
        val enabled = shell("dumpsys deviceidle enable deep")
        val forced = shell("dumpsys deviceidle force-idle")
        val deadline = System.currentTimeMillis() + 30_000
        var status = ""
        while (System.currentTimeMillis() < deadline) {
            status = shell("dumpsys deviceidle")
            if (IDLE_STATE.containsMatchIn(status)) return
            Thread.sleep(500)
        }
        fail("Device did not enter Doze (enable: $enabled, force: $forced):\n$status")
    }

    private fun exitDoze() {
        shell("dumpsys deviceidle unforce")
        shell("settings delete global device_idle_constants")
        shell("dumpsys battery reset")
    }

    private fun waitForNotification(id: Int, timeoutMs: Long): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (manager.activeNotifications.any { it.id == id }) return true
            Thread.sleep(250)
        }
        return false
    }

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
        itemName = "Doze Test Cannon",
        levelBefore = 1,
        levelTarget = 2,
        startedAt = null,
        finishAt = finishAt,
        importedAt = null,
        updatedAt = finishAt,
        sourceId = "doze-test",
        confidence = "HIGH"
    )

    companion object {
        private const val REQUEST_CODE = 987_654
        private const val DOZE_CONSTANTS =
            "inactive_to=10000,sensing_to=0,locating_to=0,idle_after_inactive_to=0," +
                "idle_pending_to=5000,max_idle_pending_to=5000,idle_to=10000,max_idle_to=20000," +
                "min_time_to_alarm=5000"
        private val IDLE_STATE = Regex("mState=IDLE\\b|State: IDLE\\b")
    }
}
