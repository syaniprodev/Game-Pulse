package com.gamepulse.data.local

import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    private val now: Instant = Instant.parse("2026-12-13T05:00:00Z")

    private val snapshot = ResourceSnapshot(
        id = 7L,
        game = Game.WUTHERING_WAVES,
        resourceType = ResourceType.WAVEPLATE,
        currentValue = 180,
        maximumValue = 240,
        observedAt = now,
        regenerationInterval = Duration.ofMinutes(6),
        sourceId = "manual",
        syncStatus = SyncStatus.MANUAL
    )

    private val timer = UpgradeTimer(
        id = 3L,
        accountId = "local",
        villageType = VillageType.HOME_VILLAGE,
        category = UpgradeCategory.PET_HOUSE,
        itemName = "Pet upgrade",
        levelBefore = 2,
        levelTarget = 3,
        startedAt = now,
        finishAt = now.plusSeconds(3_600),
        importedAt = null,
        updatedAt = now,
        sourceId = "manual",
        confidence = TimerConfidence.HIGH
    )

    @Test
    fun resourceSnapshotRoundTripsThroughEntity() {
        assertEquals(snapshot, snapshot.toEntity().toDomain())
    }

    @Test
    fun upgradeTimerRoundTripsThroughEntity() {
        assertEquals(timer, timer.toEntity().toDomain())
    }

    @Test
    fun unknownStoredEnumIsDroppedInsteadOfCrashing() {
        val corrupt = ResourceSnapshotEntity(
            id = 1L,
            game = "UNKNOWN_GAME",
            resourceType = ResourceType.ORIGINAL_RESIN.name,
            currentValue = 10,
            maximumValue = 200,
            observedAt = now.toEpochMilli(),
            regenerationIntervalSeconds = 480,
            sourceId = "manual",
            syncStatus = SyncStatus.MANUAL.name
        )
        assertNull(corrupt.toDomainOrNull())
    }

    @Test
    fun invalidStoredTimerValuesAreDropped() {
        val corrupt = UpgradeTimerEntity(
            id = 1L,
            accountId = null,
            villageType = VillageType.HOME_VILLAGE.name,
            category = UpgradeCategory.BUILDER.name,
            itemName = " ",
            levelBefore = null,
            levelTarget = null,
            startedAt = null,
            finishAt = now.toEpochMilli(),
            importedAt = null,
            updatedAt = now.toEpochMilli(),
            sourceId = "manual",
            confidence = TimerConfidence.UNKNOWN.name
        )
        assertNull(corrupt.toDomainOrNull())
    }
}
