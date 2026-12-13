package com.gamepulse.data.local

import android.content.Context
import androidx.room.Room

object GamePulseDatabaseProvider {
    @Volatile
    private var instance: GamePulseDatabase? = null

    fun get(context: Context): GamePulseDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                GamePulseDatabase::class.java,
                "gamepulse.db"
            ).build().also { instance = it }
        }
}
