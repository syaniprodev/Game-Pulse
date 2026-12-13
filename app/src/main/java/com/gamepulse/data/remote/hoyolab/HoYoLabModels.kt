package com.gamepulse.data.remote.hoyolab

enum class HoYoLabServer(val wireValue: String, val label: String) {
    USA("os_usa", "USA"),
    EUROPE("os_euro", "EU"),
    ASIA("os_asia", "Asia"),
    TW_HK_MO("os_cht", "TW")
}

data class HoYoLabCredentials(
    val cookie: String,
    val uid: String,
    val server: HoYoLabServer
) {
    init {
        require(isValidCookie(cookie)) {
            "cookie must contain ltoken/ltoken_v2 and ltuid/ltuid_v2"
        }
        require(UID_PATTERN.matches(uid)) { "uid must be 8 to 10 digits" }
    }

    companion object {
        val UID_PATTERN: Regex = Regex("^\\d{8,10}$")

        fun isValidCookie(cookie: String): Boolean {
            val names = cookie.split(';')
                .map { it.substringBefore('=').trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            val hasToken = "ltoken_v2" in names || "ltoken" in names
            val hasUid = "ltuid_v2" in names || "ltuid" in names
            return hasToken && hasUid
        }
    }
}

data class HoYoLabDailyNote(
    val currentResin: Int,
    val maxResin: Int,
    val resinRecoverySeconds: Long
)

sealed interface HoYoLabError {
    data class SessionExpired(val retcode: Int) : HoYoLabError
    data class ServerRejected(val retcode: Int, val message: String) : HoYoLabError
    data class MalformedResponse(val detail: String) : HoYoLabError
    data class Transport(val detail: String) : HoYoLabError
    data class Storage(val detail: String) : HoYoLabError
}

sealed interface HoYoLabResult<out T> {
    data class Success<T>(val value: T) : HoYoLabResult<T>
    data class Failure(val error: HoYoLabError) : HoYoLabResult<Nothing>
}
