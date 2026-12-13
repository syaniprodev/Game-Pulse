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
import com.gamepulse.domain.reminder.ReminderKind

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 0)
        ReminderScheduler(context).markDelivered(requestCode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channel = if (intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == ReminderKind.TIMER_COMPLETE.name) {
            NotificationChannels.UPGRADE_ALERTS
        } else {
            NotificationChannels.RESOURCE_ALERTS
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "GamePulse")
            .setContentText(intent.getStringExtra(ReminderScheduler.EXTRA_BODY))
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(requestCode, notification)
    }
}
