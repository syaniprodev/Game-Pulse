package com.gamepulse.data.remote.wuwa

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository

/**
 * Fetches the launcher role data and stores it as a normalised Waveplate snapshot.
 * The previous snapshot is preserved on any failure.
 */
class WuwaLauncherResourceProvider(
    private val client: WuwaLauncherClient,
    private val repository: ResourceRepository,
    private val clock: Clock = SystemClock
) {

    suspend fun sync(
        credentials: WuwaLauncherCredentials,
        config: ResourceConfig = GameMechanics.WuwaWaveplate
    ): WuwaResult<ResourceSnapshot> {
        val player = when (val fetched = client.fetchPlayerData(credentials)) {
            is WuwaResult.Success -> fetched.value
            is WuwaResult.Failure -> return fetched
        }

        val snapshot = ResourceSnapshot(
            game = config.game,
            resourceType = config.resourceType,
            currentValue = player.energy,
            maximumValue = player.maxEnergy,
            observedAt = clock.now(),
            regenerationInterval = config.regenerationInterval,
            sourceId = ProviderStatusCatalog.WUWA_LAUNCHER_SOURCE_ID,
            syncStatus = SyncStatus.SYNCED
        )

        return repository.save(snapshot).fold(
            onSuccess = { WuwaResult.Success(snapshot) },
            onFailure = { error ->
                WuwaResult.Failure(
                    WuwaError.Storage(error.message ?: "Gagal menyimpan snapshot WuWa.")
                )
            }
        )
    }
}
