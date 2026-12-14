package com.gamepulse.core.notification

import com.gamepulse.data.local.GamePulseDatabase
import com.gamepulse.data.local.GamePulseDatabaseProvider

/**
 * GamePulseDatabaseProvider is a process-wide singleton; Robolectric gives each
 * test a new Application, so the previous test's database must be closed first.
 */
internal fun resetGamePulseDatabase() {
    val field = GamePulseDatabaseProvider::class.java.getDeclaredField("instance")
    field.isAccessible = true
    (field.get(GamePulseDatabaseProvider) as GamePulseDatabase?)?.close()
    field.set(GamePulseDatabaseProvider, null)
}
