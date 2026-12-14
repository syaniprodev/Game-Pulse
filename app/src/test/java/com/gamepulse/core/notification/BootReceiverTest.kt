package com.gamepulse.core.notification

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.VillageType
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
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BootReceiverTest {
    private lateinit var context: Application
    private lateinit var shadowAlarm: ShadowAlarmManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        shadowAlarm = shadowOf(context.getSystemService(AlarmManager::class.java))
        resetGamePulseDatabase()
    }

    @Test
    fun irrelevantBroadcastsDoNothing() {
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BATTERY_LOW))

        assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
    }

    @Test
    fun bootReschedulesFutureTimersFromRoom() = runBlocking {
        val finishAt = System.currentTimeMillis() + 3_600_000
        GamePulseDatabaseProvider.get(context).upgradeTimerDao().insert(timerEntity(finishAt))

        BootReceiver().rescheduleFromStorage(context)

        assertEquals(listOf(finishAt), shadowAlarm.scheduledAlarms.map { it.triggerAtTime })
    }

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
}
