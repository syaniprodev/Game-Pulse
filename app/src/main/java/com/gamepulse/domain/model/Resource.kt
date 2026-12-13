package com.gamepulse.domain.model

import java.time.Duration
import java.time.Instant

enum class ResourceType {
    ORIGINAL_RESIN,
    WAVEPLATE,
    WAVEPLATE_CRYSTAL
}

enum class SyncStatus {
    MANUAL,
    SYNCED,
    STALE,
    OFFLINE,
    UNKNOWN
}

data class ResourceConfig(
    val game: Game,
    val resourceType: ResourceType,
    val maximum: Int,
    val regenerationInterval: Duration
) {
    init {
        require(maximum > 0) { "maximum must be positive" }
        require(regenerationInterval >= Duration.ofSeconds(1)) {
            "regenerationInterval must be at least one second"
        }
    }

    fun snapshot(
        currentValue: Int,
        observedAt: Instant,
        sourceId: String,
        syncStatus: SyncStatus = SyncStatus.UNKNOWN
    ): ResourceSnapshot = ResourceSnapshot(
        game = game,
        resourceType = resourceType,
        currentValue = currentValue,
        maximumValue = maximum,
        observedAt = observedAt,
        regenerationInterval = regenerationInterval,
        sourceId = sourceId,
        syncStatus = syncStatus
    )
}

data class ResourceSnapshot(
    val id: Long = 0L,
    val game: Game,
    val resourceType: ResourceType,
    val currentValue: Int,
    val maximumValue: Int,
    val observedAt: Instant,
    val regenerationInterval: Duration,
    val sourceId: String,
    val syncStatus: SyncStatus = SyncStatus.UNKNOWN
) {
    init {
        require(currentValue >= 0) { "currentValue must not be negative" }
        require(maximumValue > 0) { "maximumValue must be positive" }
        require(currentValue <= maximumValue) { "currentValue must not exceed maximumValue" }
        require(regenerationInterval >= Duration.ofSeconds(1)) {
            "regenerationInterval must be at least one second"
        }
        require(sourceId.isNotBlank()) { "sourceId must not be blank" }
    }
}
