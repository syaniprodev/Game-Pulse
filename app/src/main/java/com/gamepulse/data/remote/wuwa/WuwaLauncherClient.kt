package com.gamepulse.data.remote.wuwa

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.json.JSONObject

/**
 * Calls the Kuro launcher role endpoint with the user's own launcher token.
 *
 * The endpoint is undocumented. Server code 1005 means the launcher backend is
 * still preparing the data, so it is retried a bounded number of times with a
 * linear backoff; every other error is reported immediately.
 */
class WuwaLauncherClient(
    private val transport: WuwaHttpTransport,
    private val clock: Clock = SystemClock,
    private val maxAttempts: Int = 3,
    private val retryDelayMillis: Long = 1_000,
    private val sleeper: suspend (Long) -> Unit = { delay(it) }
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
        require(retryDelayMillis >= 0) { "retryDelayMillis must not be negative" }
    }

    suspend fun fetchPlayerData(credentials: WuwaLauncherCredentials): WuwaResult<WuwaPlayerData> {
        var lastRetrying: WuwaResult.Failure? = null
        repeat(maxAttempts) { attempt ->
            val url = "$BASE_URL?_t=${clock.now().epochSecond}"
            val payload = JSONObject()
                .put("oauthCode", credentials.oauthCode)
                .put("playerId", credentials.playerId)
                .put("region", credentials.region.wireValue)
                .toString()
            val response = try {
                transport.post(url, payload, headers())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return WuwaResult.Failure(
                    WuwaError.Transport(e.message ?: "Koneksi ke server Kuro gagal.")
                )
            }
            if (response.statusCode == 429) {
                return WuwaResult.Failure(WuwaError.RateLimited)
            }
            if (response.statusCode !in 200..299) {
                return WuwaResult.Failure(
                    WuwaError.Transport("HTTP ${response.statusCode} dari server Kuro.")
                )
            }
            when (val parsed = WuwaRoleParser.parse(response.body, credentials.region)) {
                is WuwaResult.Success -> return parsed
                is WuwaResult.Failure -> {
                    if (parsed.error !is WuwaError.Retrying || attempt == maxAttempts - 1) {
                        return parsed
                    }
                    lastRetrying = parsed
                    sleeper(retryDelayMillis * (attempt + 1))
                }
            }
        }
        return lastRetrying
            ?: WuwaResult.Failure(WuwaError.MalformedResponse("Tidak ada respons dari server Kuro."))
    }

    private fun headers(): Map<String, String> = mapOf(
        "Content-Type" to "application/json",
        "Accept" to "application/json, text/plain, */*",
        "User-Agent" to USER_AGENT
    )

    companion object {
        const val BASE_URL: String = "https://pc-launcher-sdk-api.kurogame.net/game/queryRole"

        private const val USER_AGENT: String =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36 Edg/133.0.0.0"
    }
}
