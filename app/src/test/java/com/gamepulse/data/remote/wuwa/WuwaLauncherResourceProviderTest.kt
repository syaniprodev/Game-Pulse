package com.gamepulse.data.remote.wuwa

import com.gamepulse.core.time.TestClock
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.repository.ResourceRepository
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WuwaLauncherResourceProviderTest {

    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")
    private val credentials = WuwaLauncherCredentials(
        oauthCode = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        playerId = "701929833",
        region = WuwaRegion.ASIA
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

    private class StaticTransport(private val body: String) : WuwaHttpTransport {
        override suspend fun post(
            url: String,
            jsonBody: String,
            headers: Map<String, String>
        ): WuwaHttpResponse = WuwaHttpResponse(statusCode = 200, body = body)
    }

    private fun successBody(): String {
        val inner = """{"Base":{"Energy":176,"MaxEnergy":240}}""".replace("\"", "\\\"")
        return """{"code":0,"message":"success","data":{"Asia":"$inner"},"timestamp":1}"""
    }

    @Test
    fun savesSyncedWaveplateSnapshotUsingServerMaximum() = runBlocking {
        val repository = RecordingRepository()
        val client = WuwaLauncherClient(StaticTransport(successBody()), TestClock(now), sleeper = {})
        val provider = WuwaLauncherResourceProvider(client, repository, TestClock(now))

        val result = provider.sync(credentials)

        assertTrue(result is WuwaResult.Success)
        val saved = checkNotNull(repository.saved)
        assertEquals(Game.WUTHERING_WAVES, saved.game)
        assertEquals(ResourceType.WAVEPLATE, saved.resourceType)
        assertEquals(176, saved.currentValue)
        assertEquals(240, saved.maximumValue)
        assertEquals(now, saved.observedAt)
        assertEquals(Duration.ofMinutes(6), saved.regenerationInterval)
        assertEquals(SyncStatus.SYNCED, saved.syncStatus)
        assertEquals("wuwa-launcher", saved.sourceId)
    }

    @Test
    fun keepsPreviousSnapshotOnFailure() = runBlocking {
        val repository = RecordingRepository()
        val client = WuwaLauncherClient(
            StaticTransport("""{"code":1001,"message":"invalid token","data":null}"""),
            TestClock(now),
            sleeper = {}
        )
        val provider = WuwaLauncherResourceProvider(client, repository, TestClock(now))

        val result = provider.sync(credentials)

        assertTrue(result is WuwaResult.Failure)
        assertNull(repository.saved)
    }
}
