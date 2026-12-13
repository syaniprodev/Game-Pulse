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

fun ResourceSnapshot.toEntity(): ResourceSnapshotEntity = ResourceSnapshotEntity(
    id = id,
    game = game.name,
    resourceType = resourceType.name,
    currentValue = currentValue,
    maximumValue = maximumValue,
    observedAt = observedAt.toEpochMilli(),
    regenerationIntervalSeconds = regenerationInterval.seconds,
    sourceId = sourceId,
    syncStatus = syncStatus.name
)

fun ResourceSnapshotEntity.toDomain(): ResourceSnapshot = ResourceSnapshot(
    id = id,
    game = Game.valueOf(game),
    resourceType = ResourceType.valueOf(resourceType),
    currentValue = currentValue,
    maximumValue = maximumValue,
    observedAt = Instant.ofEpochMilli(observedAt),
    regenerationInterval = Duration.ofSeconds(regenerationIntervalSeconds),
    sourceId = sourceId,
    syncStatus = SyncStatus.valueOf(syncStatus)
)

fun ResourceSnapshotEntity.toDomainOrNull(): ResourceSnapshot? = try {
    toDomain()
} catch (e: IllegalArgumentException) {
    null
}

fun UpgradeTimer.toEntity(): UpgradeTimerEntity = UpgradeTimerEntity(
    id = id,
    accountId = accountId,
    villageType = villageType?.name,
    category = category.name,
    itemName = itemName,
    levelBefore = levelBefore,
    levelTarget = levelTarget,
    startedAt = startedAt?.toEpochMilli(),
    finishAt = finishAt.toEpochMilli(),
    importedAt = importedAt?.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    sourceId = sourceId,
    confidence = confidence.name
)

fun UpgradeTimerEntity.toDomain(): UpgradeTimer = UpgradeTimer(
    id = id,
    accountId = accountId,
    villageType = villageType?.let(VillageType::valueOf),
    category = UpgradeCategory.valueOf(category),
    itemName = itemName,
    levelBefore = levelBefore,
    levelTarget = levelTarget,
    startedAt = startedAt?.let(Instant::ofEpochMilli),
    finishAt = Instant.ofEpochMilli(finishAt),
    importedAt = importedAt?.let(Instant::ofEpochMilli),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    sourceId = sourceId,
    confidence = TimerConfidence.valueOf(confidence)
)

fun UpgradeTimerEntity.toDomainOrNull(): UpgradeTimer? = try {
    toDomain()
} catch (e: IllegalArgumentException) {
    null
}
