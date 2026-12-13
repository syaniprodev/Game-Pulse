package com.gamepulse.data.provider

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository

class ManualResourceProvider(
    private val repository: ResourceRepository,
    private val clock: Clock = SystemClock
) {
    fun snapshot(config: ResourceConfig, value: Int): ResourceSnapshot =
        config.snapshot(
            currentValue = value,
            observedAt = clock.now(),
            sourceId = ProviderStatusCatalog.MANUAL_SOURCE_ID,
            syncStatus = SyncStatus.MANUAL
        )

    suspend fun save(config: ResourceConfig, value: Int): Result<Unit> =
        repository.save(snapshot(config, value))
}
