package com.gamepulse.data.remote.hoyolab

import com.gamepulse.core.time.TestClock
import java.time.Instant
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoYoLabClientTest {

    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")
    private val credentials = HoYoLabCredentials(
        cookie = "ltuid_v2=123; ltoken_v2=abc",
        uid = "123456789",
        server = HoYoLabServer.ASIA
    )

    private class FakeTransport(
        private val responses: List<HoYoLabHttpResponse>
    ) : HoYoLabHttpTransport {
        data class Request(val url: String, val headers: Map<String, String>)

        val requests = mutableListOf<Request>()

        override suspend fun get(url: String, headers: Map<String, String>): HoYoLabHttpResponse {
            requests += Request(url, headers)
            return responses[minOf(requests.size - 1, responses.size - 1)]
        }
    }

    private fun successBody(): String =
        """{"retcode":0,"message":"OK","data":{"current_resin":57,"max_resin":200,"resin_recovery_time":"68245"}}"""

    private fun loginBody(): String =
        """{"retcode":10001,"message":"Please login","data":null}"""

    @Test
    fun requestsDailyNoteWithServerAndUid() = runBlocking {
        val transport = FakeTransport(listOf(HoYoLabHttpResponse(200, successBody())))
        val client = HoYoLabClient(transport, TestClock(now), Random(1))

        val result = client.fetchDailyNote(credentials)

        assertTrue(result is HoYoLabResult.Success)
        assertEquals(1, transport.requests.size)
        assertEquals(
            HoYoLabClient.BASE_URL + "?server=os_asia&role_id=123456789",
            transport.requests.first().url
        )
        val headers = transport.requests.first().headers
        assertEquals(credentials.cookie, headers["Cookie"])
        assertEquals("4", headers["x-rpc-client_type"])
        assertTrue(headers.getValue("DS").startsWith("${now.epochSecond},"))
    }

    @Test
    fun retriesWithSecondProfileOnLoginRejection() = runBlocking {
        val transport = FakeTransport(
            listOf(
                HoYoLabHttpResponse(200, loginBody()),
                HoYoLabHttpResponse(200, successBody())
            )
        )
        val client = HoYoLabClient(transport, TestClock(now), Random(1))

        val result = client.fetchDailyNote(credentials)

        assertTrue(result is HoYoLabResult.Success)
        assertEquals(2, transport.requests.size)
        assertEquals("5", transport.requests[1].headers["x-rpc-client_type"])
    }

    @Test
    fun doesNotRetryOnGenericServerError() = runBlocking {
        val transport = FakeTransport(
            listOf(HoYoLabHttpResponse(200, """{"retcode":10101,"message":"Data error"}"""))
        )
        val client = HoYoLabClient(transport, TestClock(now), Random(1))

        val result = client.fetchDailyNote(credentials)

        assertTrue(result is HoYoLabResult.Failure)
        assertEquals(1, transport.requests.size)
    }

    @Test
    fun reportsTransportFailures() = runBlocking {
        val transport = object : HoYoLabHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): HoYoLabHttpResponse =
                throw java.io.IOException("timeout")
        }
        val client = HoYoLabClient(transport, TestClock(now), Random(1))

        val result = client.fetchDailyNote(credentials)

        assertEquals(HoYoLabError.Transport("timeout"), (result as HoYoLabResult.Failure).error)
    }
}
