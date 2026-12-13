package com.gamepulse.data.remote.hoyolab

import java.security.MessageDigest
import kotlin.random.Random

/**
 * Dynamic Secret (DS) generation for the HoYoLAB daily-note endpoint.
 *
 * Both variants are documented by community implementations; which one the current
 * HoYoLAB build accepts is unconfirmed. See docs/HOYOLAB_SYNC.md.
 */
object HoYoLabDs {
    const val OVERSEAS_GEN1_SALT: String = "6s25p5ox5y14umn1p61aqyyvbvvl3lrt"
    const val OVERSEAS_GEN2_SALT: String = "h4c1d6ywfq5bsbnbhm1bzq7bxzzv6srt"

    fun gen1(timestampSeconds: Long, random: String, salt: String): String {
        require(random.isNotEmpty()) { "random must not be empty" }
        val hash = md5("salt=$salt&t=$timestampSeconds&r=$random")
        return "$timestampSeconds,$random,$hash"
    }

    fun gen2(
        timestampSeconds: Long,
        random: Int,
        salt: String,
        query: Map<String, String>,
        body: String = ""
    ): String {
        val q = queryString(query)
        val hash = md5("salt=$salt&t=$timestampSeconds&r=$random&b=$body&q=$q")
        return "$timestampSeconds,$random,$hash"
    }

    fun queryString(query: Map<String, String>): String =
        query.toSortedMap().entries.joinToString("&") { "${it.key}=${it.value}" }

    fun gen1Random(random: Random): String =
        (1..6).map { ('a' + random.nextInt(26)) }.joinToString("")

    fun gen2Random(random: Random): Int {
        val value = random.nextInt(100000, 200001)
        return if (value == 100000) 642367 else value
    }

    fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }
}

enum class HoYoLabAuthProfile(
    val clientType: String,
    val appVersion: String,
    val useGen2: Boolean
) {
    GEN1_OVERSEAS(clientType = "4", appVersion = "1.5.0", useGen2 = false),
    GEN2_OSX4(clientType = "5", appVersion = "1.5.0", useGen2 = true)
}
