package com.gamepulse.data.remote.hoyolab

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository

/**
 * Fetches the HoYoLAB daily note and stores it as a normalised Resin snapshot.
 * The previous snapshot is preserved on any failure.
 */
class HoYoLabResourceProvider(
    private val client: HoYoLabClient,
    private val repository: ResourceRepository,
    private val clock: Clock = SystemClock
) {

    suspend fun sync(
        credentials: HoYoLabCredentials,
        config: ResourceConfig = GameMechanics.GenshinResin
    ): HoYoLabResult<ResourceSnapshot> {
        val note = when (val fetched = client.fetchDailyNote(credentials)) {
            is HoYoLabResult.Success -> fetched.value
            is HoYoLabResult.Failure -> return fetched
        }

        val snapshot = ResourceSnapshot(
            game = config.game,
            resourceType = config.resourceType,
            currentValue = note.currentResin,
            maximumValue = note.maxResin,
            observedAt = clock.now(),
            regenerationInterval = config.regenerationInterval,
            sourceId = ProviderStatusCatalog.HOYOLAB_SOURCE_ID,
            syncStatus = SyncStatus.SYNCED
        )

        return repository.save(snapshot).fold(
            onSuccess = { HoYoLabResult.Success(snapshot) },
            onFailure = { error ->
                HoYoLabResult.Failure(
                    HoYoLabError.Storage(error.message ?: "Gagal menyimpan snapshot HoYoLAB.")
                )
            }
        )
    }
}
