package com.gamepulse

import android.app.Application
import com.gamepulse.core.notification.NotificationChannels

class GamePulseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.create(this)
    }
}
