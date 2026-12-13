package com.gamepulse.data.remote.hoyolab

import com.gamepulse.core.time.TestClock
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository
import java.time.Duration
import java.time.Instant
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoYoLabResourceProviderTest {

    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")
    private val credentials = HoYoLabCredentials(
        cookie = "ltuid_v2=123; ltoken_v2=abc",
        uid = "123456789",
        server = HoYoLabServer.ASIA
    )

    private class RecordingRepository : ResourceRepository {
        var saved: ResourceSnapshot? = null

        override fun observeAll(): Flow<List<ResourceSnapshot>> = emptyFlow()

        override fun observe(game: Game, resourceType: ResourceType): Flow<ResourceSnapshot?> =
            flowOf(null)

        override suspend fun save(snapshot: ResourceSnapshot): Result<Unit> {
            saved = snapshot
            return Result.success(Unit)
        }
    }

    private class StaticTransport(private val body: String) : HoYoLabHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): HoYoLabHttpResponse =
            HoYoLabHttpResponse(statusCode = 200, body = body)
    }

    @Test
    fun savesSyncedSnapshotUsingServerMaximum() = runBlocking {
        val repository = RecordingRepository()
        val body =
            """{"retcode":0,"data":{"current_resin":210,"max_resin":220,"resin_recovery_time":"600"}}"""
        val client = HoYoLabClient(StaticTransport(body), TestClock(now), Random(1))
        val provider = HoYoLabResourceProvider(client, repository, TestClock(now))

        val result = provider.sync(credentials)

        assertTrue(result is HoYoLabResult.Success)
        val saved = checkNotNull(repository.saved)
        assertEquals(210, saved.currentValue)
        assertEquals(220, saved.maximumValue)
        assertEquals(now, saved.observedAt)
        assertEquals(Duration.ofMinutes(8), saved.regenerationInterval)
        assertEquals(SyncStatus.SYNCED, saved.syncStatus)
        assertEquals("hoyolab", saved.sourceId)
    }

    @Test
    fun keepsPreviousSnapshotOnFailure() = runBlocking {
        val repository = RecordingRepository()
        val body = """{"retcode":10001,"message":"Please login","data":null}"""
        val client = HoYoLabClient(StaticTransport(body), TestClock(now), Random(1))
        val provider = HoYoLabResourceProvider(client, repository, TestClock(now))

        val result = provider.sync(credentials)

        assertTrue(result is HoYoLabResult.Failure)
        assertNull(repository.saved)
    }
}
