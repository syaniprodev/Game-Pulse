package com.gamepulse.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.repository.RoomResourceRepository
import com.gamepulse.data.repository.RoomUpgradeTimerRepository
import com.gamepulse.domain.reminder.ReminderPlanner
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESCHEDULE_ACTIONS) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleFromStorage(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /** Re-plans every reminder from Room; split from the broadcast lifecycle so tests can await it. */
    internal suspend fun rescheduleFromStorage(context: Context) {
        val database = GamePulseDatabaseProvider.get(context)
        val snapshots = RoomResourceRepository(database.resourceSnapshotDao()).observeAll().first()
        val timers = RoomUpgradeTimerRepository(database.upgradeTimerDao()).observeAll().first()
        ReminderScheduler(context).reschedule(
            ReminderPlanner.plan(
                snapshots,
                timers,
                Instant.now(),
                ReminderRequestCodeStore(context)
            )
        )
    }

    companion object {
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            // AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED (API 31);
            // the literal keeps the API-31 constant out of a minSdk 26 class initializer.
            ACTION_EXACT_ALARM_PERMISSION_CHANGED
        )

        private const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
