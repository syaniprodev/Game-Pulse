package com.gamepulse.data.remote.wuwa

import com.gamepulse.core.time.TestClock
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WuwaLauncherClientTest {

    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")
    private val credentials = WuwaLauncherCredentials(
        oauthCode = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        playerId = "701929833",
        region = WuwaRegion.ASIA
    )

    private class FakeTransport(
        private val responses: List<WuwaHttpResponse>
    ) : WuwaHttpTransport {
        data class Request(val url: String, val body: String, val headers: Map<String, String>)

        val requests = mutableListOf<Request>()

        override suspend fun post(
            url: String,
            jsonBody: String,
            headers: Map<String, String>
        ): WuwaHttpResponse {
            requests += Request(url, jsonBody, headers)
            return responses[minOf(requests.size - 1, responses.size - 1)]
        }
    }

    private fun successBody(): String {
        val inner = """{"Base":{"Energy":176,"MaxEnergy":240}}""".replace("\"", "\\\"")
        return """{"code":0,"message":"success","data":{"Asia":"$inner"},"timestamp":1}"""
    }

    private fun retryingBody(): String = """{"code":1005,"message":"retrying","data":null}"""

    @Test
    fun postsTokenUidAndRegion() = runBlocking {
        val transport = FakeTransport(listOf(WuwaHttpResponse(200, successBody())))
        val client = WuwaLauncherClient(transport, TestClock(now), sleeper = {})

        val result = client.fetchPlayerData(credentials)

        assertTrue(result is WuwaResult.Success)
        assertEquals(1, transport.requests.size)
        val request = transport.requests.first()
        assertEquals("${WuwaLauncherClient.BASE_URL}?_t=${now.epochSecond}", request.url)
        assertTrue(request.body.contains("\"oauthCode\":\"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa\""))
        assertTrue(request.body.contains("\"playerId\":\"701929833\""))
        assertTrue(request.body.contains("\"region\":\"Asia\""))
        assertEquals("application/json", request.headers["Content-Type"])
    }

    @Test
    fun retriesRetryingCodeWithBackoff() = runBlocking {
        val delays = mutableListOf<Long>()
        val transport = FakeTransport(
            listOf(WuwaHttpResponse(200, retryingBody()), WuwaHttpResponse(200, successBody()))
        )
        val client = WuwaLauncherClient(
            transport,
            TestClock(now),
            retryDelayMillis = 1_000,
            sleeper = { delays += it }
        )

        val result = client.fetchPlayerData(credentials)

        assertTrue(result is WuwaResult.Success)
        assertEquals(2, transport.requests.size)
        assertEquals(listOf(1_000L), delays)
    }

    @Test
    fun stopsAfterMaxAttempts() = runBlocking {
        val transport = FakeTransport(listOf(WuwaHttpResponse(200, retryingBody())))
        val client = WuwaLauncherClient(transport, TestClock(now), maxAttempts = 3, sleeper = {})

        val result = client.fetchPlayerData(credentials)

        assertTrue((result as WuwaResult.Failure).error is WuwaError.Retrying)
        assertEquals(3, transport.requests.size)
    }

    @Test
    fun doesNotRetryInvalidToken() = runBlocking {
        val transport = FakeTransport(
            listOf(WuwaHttpResponse(200, """{"code":1001,"message":"invalid token","data":null}"""))
        )
        val client = WuwaLauncherClient(transport, TestClock(now), sleeper = {})

        val result = client.fetchPlayerData(credentials)

        assertTrue((result as WuwaResult.Failure).error is WuwaError.InvalidToken)
        assertEquals(1, transport.requests.size)
    }

    @Test
    fun reportsRateLimit() = runBlocking {
        val transport = FakeTransport(listOf(WuwaHttpResponse(429, "")))
        val client = WuwaLauncherClient(transport, TestClock(now), sleeper = {})

        val result = client.fetchPlayerData(credentials)

        assertEquals(WuwaError.RateLimited, (result as WuwaResult.Failure).error)
        assertEquals(1, transport.requests.size)
    }

    @Test
    fun reportsTransportFailure() = runBlocking {
        val transport = object : WuwaHttpTransport {
            override suspend fun post(
                url: String,
                jsonBody: String,
                headers: Map<String, String>
            ): WuwaHttpResponse = throw java.io.IOException("timeout")
        }
        val client = WuwaLauncherClient(transport, TestClock(now), sleeper = {})

        val result = client.fetchPlayerData(credentials)

        assertEquals(WuwaError.Transport("timeout"), (result as WuwaResult.Failure).error)
    }
}
