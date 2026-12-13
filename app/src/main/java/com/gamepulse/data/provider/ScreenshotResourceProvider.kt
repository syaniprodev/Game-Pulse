package com.gamepulse.data.provider

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository

/**
 * Stores a value confirmed by the user after local OCR of a selected screenshot.
 * The source id keeps the screenshot origin visible; the value is user-confirmed,
 * so it uses the manual sync status rather than a provider sync status.
 */
class ScreenshotResourceProvider(
    private val repository: ResourceRepository,
    private val clock: Clock = SystemClock
) {
    fun snapshot(config: ResourceConfig, value: Int): ResourceSnapshot =
        config.snapshot(
            currentValue = value,
            observedAt = clock.now(),
            sourceId = ProviderStatusCatalog.SCREENSHOT_OCR_SOURCE_ID,
            syncStatus = SyncStatus.MANUAL
        )

    suspend fun save(config: ResourceConfig, value: Int): Result<Unit> =
        repository.save(snapshot(config, value))
}
