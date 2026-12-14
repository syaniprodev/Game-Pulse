package com.gamepulse.core.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.app.NotificationCompat
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.reminder.ReminderKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNotificationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderReceiverTest {
    private lateinit var context: Application
    private lateinit var receiver: ReminderReceiver
    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        receiver = ReminderReceiver()
        prefs = context.getSharedPreferences("gamepulse_reminders", Context.MODE_PRIVATE)
        NotificationChannels.create(context)
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        resetGamePulseDatabase()
    }

    @Test
    fun invalidRequestCodeIsIgnored() {
        receiver.onReceive(context, fallbackIntent(0))

        assertTrue(notifications().allNotifications.isEmpty())
    }

    @Test
    fun deniedNotificationPermissionSkipsDeliveryButMarksTheCode() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        prefs.edit().putStringSet("scheduled_alarms", setOf("5=1000")).apply()

        receiver.onReceive(context, fallbackIntent(5))

        assertTrue(prefs.getStringSet("scheduled_alarms", emptySet()).isNullOrEmpty())
        assertTrue(notifications().allNotifications.isEmpty())
    }

    @Test
    fun fallbackContentIsPostedWhenTheKindIsMissing() = runBlocking {
        receiver.deliver(context, fallbackIntent(5), 5)

        val posted = checkNotNull(notifications().getNotification(5))
        assertEquals("Baked title", posted.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals("Baked body", posted.extras.getString(NotificationCompat.EXTRA_TEXT))
        assertEquals(NotificationChannels.RESOURCE_ALERTS, posted.channelId)
    }

    @Test
    fun completedTimerIsPostedThenDroppedAfterDeletion() = runBlocking {
        val dao = GamePulseDatabaseProvider.get(context).upgradeTimerDao()
        val timerId = dao.insert(timerEntity(finishAt = System.currentTimeMillis() - 60_000))

        receiver.deliver(context, timerIntent(5, timerId), 5)

        val posted = checkNotNull(notifications().getNotification(5))
        assertEquals("Clash of Clans: builder ready", posted.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals(NotificationChannels.UPGRADE_ALERTS, posted.channelId)

        dao.deleteById(timerId)
        receiver.deliver(context, timerIntent(6, timerId), 6)

        assertEquals(1, notifications().allNotifications.size)
    }

    private fun fallbackIntent(requestCode: Int): Intent =
        Intent(ReminderScheduler.ACTION_REMIND)
            .putExtra(ReminderScheduler.EXTRA_REQUEST_CODE, requestCode)
            .putExtra(ReminderScheduler.EXTRA_TITLE, "Baked title")
            .putExtra(ReminderScheduler.EXTRA_BODY, "Baked body")

    private fun timerIntent(requestCode: Int, timerId: Long): Intent =
        Intent(ReminderScheduler.ACTION_REMIND)
            .putExtra(ReminderScheduler.EXTRA_REQUEST_CODE, requestCode)
            .putExtra(ReminderScheduler.EXTRA_KIND, ReminderKind.TIMER_COMPLETE.name)
            .putExtra(ReminderScheduler.EXTRA_TIMER_ID, timerId)

    private fun timerEntity(finishAt: Long) = UpgradeTimerEntity(
        accountId = null,
        villageType = VillageType.HOME_VILLAGE.name,
        category = UpgradeCategory.BUILDER.name,
        itemName = "Test Cannon",
        levelBefore = null,
        levelTarget = 2,
        startedAt = null,
        finishAt = finishAt,
        importedAt = null,
        updatedAt = System.currentTimeMillis(),
        sourceId = "manual",
        confidence = TimerConfidence.MEDIUM.name
    )

    private fun notifications(): ShadowNotificationManager =
        shadowOf(context.getSystemService(NotificationManager::class.java))
}
