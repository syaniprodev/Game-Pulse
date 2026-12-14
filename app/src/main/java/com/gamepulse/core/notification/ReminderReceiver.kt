package com.gamepulse.core.notification

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gamepulse.MainActivity
import com.gamepulse.R
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.repository.RoomResourceRepository
import com.gamepulse.data.repository.RoomUpgradeTimerRepository
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.regeneration.RegenerationCalculator
import com.gamepulse.domain.reminder.ReminderKind
import com.gamepulse.domain.reminder.ReminderText
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, -1)
        if (requestCode <= 0) return
        ReminderScheduler(context).markDelivered(requestCode)
        if (!canPostNotifications(context)) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                deliver(appContext, intent, requestCode)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /** Resolves and posts one reminder; split from the broadcast lifecycle so tests can await it. */
    internal suspend fun deliver(context: Context, intent: Intent, requestCode: Int) {
        val content = resolveContent(context, intent) ?: return
        postNotification(context, requestCode, intent, content)
    }

    /**
     * Re-derives the reminder from stored data at delivery time. An alarm can
     * fire late (inexact fallback, Doze) or after its source changed, so the
     * baked-in text is only a fallback; a reminder that no longer applies is
     * dropped instead of shown with stale values.
     */
    private suspend fun resolveContent(context: Context, intent: Intent): ReminderContent? {
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND)
            ?.let { name -> ReminderKind.entries.firstOrNull { it.name == name } }
            ?: return fallbackContent(intent)
        val database = GamePulseDatabaseProvider.get(context)
        val now = Instant.now()
        return when (kind) {
            ReminderKind.TIMER_COMPLETE -> {
                val timerId = intent.getLongExtra(ReminderScheduler.EXTRA_TIMER_ID, -1L)
                if (timerId <= 0L) return fallbackContent(intent)
                val timer = RoomUpgradeTimerRepository(database.upgradeTimerDao())
                    .observeAll().first().firstOrNull { it.id == timerId }
                    ?: return null
                if (timer.finishAt.isAfter(now)) return null
                ReminderContent(ReminderText.timerTitle(timer.category), ReminderText.timerBody(timer))
            }
            ReminderKind.RESOURCE_THRESHOLD -> {
                val game = intent.getStringExtra(ReminderScheduler.EXTRA_GAME)
                    ?.let { name -> Game.entries.firstOrNull { it.name == name } }
                    ?: return fallbackContent(intent)
                val type = intent.getStringExtra(ReminderScheduler.EXTRA_RESOURCE_TYPE)
                    ?.let { name -> ResourceType.entries.firstOrNull { it.name == name } }
                    ?: return fallbackContent(intent)
                val percent = intent.getIntExtra(ReminderScheduler.EXTRA_THRESHOLD_PERCENT, -1)
                if (percent < 0) return fallbackContent(intent)
                val snapshot = RoomResourceRepository(database.resourceSnapshotDao())
                    .observe(game, type).first() ?: return null
                val current = RegenerationCalculator().stateAt(snapshot, now).currentValue
                if (current < snapshot.maximumValue * percent / 100) return null
                ReminderContent(
                    ReminderText.resourceTitle(game, type, percent),
                    ReminderText.resourceBody(type, current, snapshot.maximumValue, percent)
                )
            }
        }
    }

    private fun fallbackContent(intent: Intent): ReminderContent? {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return null
        return ReminderContent(title, intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "")
    }

    private fun postNotification(
        context: Context,
        requestCode: Int,
        intent: Intent,
        content: ReminderContent
    ) {
        val channel = if (intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == ReminderKind.TIMER_COMPLETE.name) {
            NotificationChannels.UPGRADE_ALERTS
        } else {
            NotificationChannels.RESOURCE_ALERTS
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_GAME, intent.getStringExtra(ReminderScheduler.EXTRA_GAME))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setWhen(intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, System.currentTimeMillis()))
            .setShowWhen(true)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        } catch (_: SecurityException) {
            // Permission can be revoked while the receiver reads reminder data from Room.
            return
        }
    }

    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private data class ReminderContent(val title: String, val body: String)
}
