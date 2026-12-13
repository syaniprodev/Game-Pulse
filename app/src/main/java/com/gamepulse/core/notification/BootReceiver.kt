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
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = GamePulseDatabaseProvider.get(context)
                val snapshots = RoomResourceRepository(database.resourceSnapshotDao()).observeAll().first()
                val timers = RoomUpgradeTimerRepository(database.upgradeTimerDao()).observeAll().first()
                ReminderScheduler(context).reschedule(
                    ReminderPlanner.plan(snapshots, timers, Instant.now())
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
