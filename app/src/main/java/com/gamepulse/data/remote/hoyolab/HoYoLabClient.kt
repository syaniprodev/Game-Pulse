package com.gamepulse.data.remote.hoyolab

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import kotlin.random.Random
import kotlinx.coroutines.CancellationException

/**
 * Calls the HoYoLAB daily-note endpoint with the user's own session cookie.
 *
 * The endpoint is private and unofficial. Two documented DS profiles are tried in
 * order because which one is accepted is unconfirmed; at most one retry happens,
 * and only for authentication-style rejections.
 */
class HoYoLabClient(
    private val transport: HoYoLabHttpTransport,
    private val clock: Clock = SystemClock,
    private val random: Random = Random.Default,
    private val profiles: List<HoYoLabAuthProfile> = listOf(
        HoYoLabAuthProfile.GEN1_OVERSEAS,
        HoYoLabAuthProfile.GEN2_OSX4
    )
) {

    suspend fun fetchDailyNote(credentials: HoYoLabCredentials): HoYoLabResult<HoYoLabDailyNote> {
        var lastFailure: HoYoLabResult.Failure? = null
        for (profile in profiles) {
            val query = linkedMapOf(
                "server" to credentials.server.wireValue,
                "role_id" to credentials.uid
            )
            val url = "$BASE_URL?" + query.entries.joinToString("&") { "${it.key}=${it.value}" }
            val response = try {
                transport.get(url, headers(credentials, profile, query))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return HoYoLabResult.Failure(
                    HoYoLabError.Transport(e.message ?: "Koneksi ke HoYoLAB gagal.")
                )
            }
            if (response.statusCode !in 200..299) {
                return HoYoLabResult.Failure(
                    HoYoLabError.Transport("HTTP ${response.statusCode} dari HoYoLAB.")
                )
            }
            when (val parsed = HoYoLabDailyNoteParser.parse(response.body)) {
                is HoYoLabResult.Success -> return parsed
                is HoYoLabResult.Failure -> {
                    lastFailure = parsed
                    if (!isRetryable(parsed.error)) return parsed
                }
            }
        }
        return lastFailure
            ?: HoYoLabResult.Failure(HoYoLabError.MalformedResponse("Tidak ada profil autentikasi."))
    }

    private fun isRetryable(error: HoYoLabError): Boolean = when (error) {
        is HoYoLabError.SessionExpired -> true
        is HoYoLabError.ServerRejected -> error.retcode == -100
        else -> false
    }

    private fun headers(
        credentials: HoYoLabCredentials,
        profile: HoYoLabAuthProfile,
        query: Map<String, String>
    ): Map<String, String> {
        val timestamp = clock.now().epochSecond
        val ds = if (profile.useGen2) {
            HoYoLabDs.gen2(
                timestampSeconds = timestamp,
                random = HoYoLabDs.gen2Random(random),
                salt = HoYoLabDs.OVERSEAS_GEN2_SALT,
                query = query
            )
        } else {
            HoYoLabDs.gen1(
                timestampSeconds = timestamp,
                random = HoYoLabDs.gen1Random(random),
                salt = HoYoLabDs.OVERSEAS_GEN1_SALT
            )
        }
        return mapOf(
            "Cookie" to credentials.cookie,
            "DS" to ds,
            "x-rpc-app_version" to profile.appVersion,
            "x-rpc-client_type" to profile.clientType,
            "x-rpc-language" to "en-us",
            "User-Agent" to USER_AGENT,
            "Referer" to "https://hoyolab.com"
        )
    }

    companion object {
        const val BASE_URL: String =
            "https://sg-public-api.hoyolab.com/event/game_record/genshin/api/dailyNote"

        private const val USER_AGENT: String =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}
