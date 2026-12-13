package com.gamepulse.domain.model

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameMechanicsTest {
    @Test
    fun genshinResinDefaultsMatchSpec() {
        assertEquals(200, GameMechanics.GenshinResin.maximum)
        assertEquals(Duration.ofMinutes(8), GameMechanics.GenshinResin.regenerationInterval)
        assertEquals(ResourceType.ORIGINAL_RESIN, GameMechanics.GenshinResin.resourceType)
    }

    @Test
    fun wuwaWaveplateDefaultsMatchSpec() {
        assertEquals(240, GameMechanics.WuwaWaveplate.maximum)
        assertEquals(Duration.ofMinutes(6), GameMechanics.WuwaWaveplate.regenerationInterval)
        assertEquals(ResourceType.WAVEPLATE, GameMechanics.WuwaWaveplate.resourceType)
    }

    @Test
    fun waveplateCrystalHasNoRegenerationDefault() {
        assertTrue(GameMechanics.all.none { it.resourceType == ResourceType.WAVEPLATE_CRYSTAL })
    }

    @Test
    fun snapshotFromConfigCarriesMechanics() {
        val observedAt = Instant.parse("2026-01-01T00:00:00Z")
        val snapshot = GameMechanics.GenshinResin.snapshot(120, observedAt, "manual", SyncStatus.MANUAL)
        assertEquals(Game.GENSHIN, snapshot.game)
        assertEquals(ResourceType.ORIGINAL_RESIN, snapshot.resourceType)
        assertEquals(200, snapshot.maximumValue)
        assertEquals(Duration.ofMinutes(8), snapshot.regenerationInterval)
        assertEquals(observedAt, snapshot.observedAt)
        assertEquals(SyncStatus.MANUAL, snapshot.syncStatus)
    }

    @Test
    fun invalidResourceConfigIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ResourceConfig(
                game = Game.GENSHIN,
                resourceType = ResourceType.ORIGINAL_RESIN,
                maximum = 0,
                regenerationInterval = Duration.ofMinutes(8)
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ResourceConfig(
                game = Game.GENSHIN,
                resourceType = ResourceType.ORIGINAL_RESIN,
                maximum = 200,
                regenerationInterval = Duration.ZERO
            )
        }
    }
}
