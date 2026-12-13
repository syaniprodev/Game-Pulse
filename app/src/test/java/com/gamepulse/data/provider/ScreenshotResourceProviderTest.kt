package com.gamepulse.data.provider

import com.gamepulse.core.time.TestClock
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenshotResourceProviderTest {

    private val now: Instant = Instant.parse("2026-01-01T00:00:00Z")

    private class RecordingRepository : ResourceRepository {
        var saved: ResourceSnapshot? = null

        override fun observeAll(): Flow<List<ResourceSnapshot>> = emptyFlow()

        override fun observe(game: Game, resourceType: ResourceType): Flow<ResourceSnapshot?> = flowOf(null)

        override suspend fun save(snapshot: ResourceSnapshot): Result<Unit> {
            saved = snapshot
            return Result.success(Unit)
        }
    }

    @Test
    fun savePersistsConfirmedScreenshotSnapshot() = runBlocking {
        val repository = RecordingRepository()
        val provider = ScreenshotResourceProvider(repository, TestClock(now))

        provider.save(GameMechanics.WuwaWaveplate, 133).getOrThrow()

        val saved = checkNotNull(repository.saved)
        assertEquals(133, saved.currentValue)
        assertEquals(240, saved.maximumValue)
        assertEquals(now, saved.observedAt)
        assertEquals(SyncStatus.MANUAL, saved.syncStatus)
        assertEquals("screenshot-ocr", saved.sourceId)
    }
}
