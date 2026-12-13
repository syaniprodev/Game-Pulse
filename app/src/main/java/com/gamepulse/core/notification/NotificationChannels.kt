package com.gamepulse.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val RESOURCE_ALERTS = "resource_alerts"
    const val UPGRADE_ALERTS = "upgrade_alerts"

    fun create(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(
                    RESOURCE_ALERTS,
                    "Resource alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Resin and Waveplate threshold reminders (80%, 90%, 100%)."
                },
                NotificationChannel(
                    UPGRADE_ALERTS,
                    "Upgrade alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Clash of Clans builder, laboratory, pet and Builder Base completion reminders."
                }
            )
        )
    }
}
