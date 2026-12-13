package com.gamepulse.data.backup

import com.gamepulse.data.SavedAccent
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    private val snapshot = ResourceSnapshotEntity(
        id = 7,
        game = "GENSHIN",
        resourceType = "ORIGINAL_RESIN",
        currentValue = 120,
        maximumValue = 200,
        observedAt = 1_700_000_000_000,
        regenerationIntervalSeconds = 480,
        sourceId = "manual",
        syncStatus = "MANUAL"
    )

    private val timer = UpgradeTimerEntity(
        id = 9,
        accountId = null,
        villageType = "HOME_VILLAGE",
        category = "PET_HOUSE",
        itemName = "Pet House",
        levelBefore = 3,
        levelTarget = 4,
        startedAt = null,
        finishAt = 1_700_003_600_000,
        importedAt = null,
        updatedAt = 1_700_000_100_000,
        sourceId = "manual",
        confidence = "HIGH"
    )

    private val settings = SavedSettings(
        glassMode = "BALANCE",
        themeMode = "DARK",
        accents = mapOf("Genshin" to SavedAccent("#E8B65C", "#D88C42"))
    )

    @Test
    fun roundTripPreservesDataAndDropsRowIds() {
        val encoded = BackupCodec.encode(BackupPayload(listOf(snapshot), listOf(timer), settings), 1_700_000_200_000)
        val decoded = BackupCodec.decode(encoded)

        assertEquals(1, decoded.snapshots.size)
        val restoredSnapshot = decoded.snapshots.single()
        assertEquals(0L, restoredSnapshot.id)
        assertEquals(snapshot.copy(id = 0), restoredSnapshot)

        assertEquals(1, decoded.timers.size)
        val restoredTimer = decoded.timers.single()
        assertEquals(0L, restoredTimer.id)
        assertEquals(timer.copy(id = 0), restoredTimer)

        assertEquals(settings, decoded.settings)
    }

    @Test
    fun emptyPayloadRoundTrips() {
        val decoded = BackupCodec.decode(BackupCodec.encode(BackupPayload(emptyList(), emptyList(), SavedSettings()), 1))
        assertEquals(emptyList<ResourceSnapshotEntity>(), decoded.snapshots)
        assertEquals(emptyList<UpgradeTimerEntity>(), decoded.timers)
        assertNull(decoded.settings.glassMode)
        assertNull(decoded.settings.themeMode)
        assertEquals(emptyMap<String, SavedAccent>(), decoded.settings.accents)
    }

    @Test
    fun rejectsMalformedJson() {
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("{") }
    }

    @Test
    fun rejectsUnknownFormat() {
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"format":"Other","version":1}""")
        }
    }

    @Test
    fun rejectsUnsupportedVersion() {
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"format":"GamePulse backup","version":2}""")
        }
    }

    @Test
    fun rejectsDuplicateSnapshots() {
        val duplicate = BackupCodec.encode(BackupPayload(listOf(snapshot, snapshot.copy(id = 8)), emptyList(), SavedSettings()), 1)
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode(duplicate) }
    }

    @Test
    fun rejectsInvalidAccentHex() {
        val encoded = BackupCodec.encode(
            BackupPayload(emptyList(), emptyList(), SavedSettings(accents = mapOf("Genshin" to SavedAccent("gold", "#D88C42")))),
            1
        )
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode(encoded) }
    }

    @Test
    fun rejectsCategoryInWrongVillage() {
        val encoded = BackupCodec.encode(
            BackupPayload(emptyList(), listOf(timer.copy(villageType = "BUILDER_BASE")), SavedSettings()),
            1
        )
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode(encoded) }
    }

    @Test
    fun rejectsUnknownEnumValues() {
        val encoded = BackupCodec.encode(
            BackupPayload(listOf(snapshot.copy(game = "FORTNITE")), emptyList(), SavedSettings()),
            1
        )
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode(encoded) }
    }
}
