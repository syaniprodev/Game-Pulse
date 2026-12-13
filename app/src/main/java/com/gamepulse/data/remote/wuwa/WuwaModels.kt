package com.gamepulse.data.remote.wuwa

enum class WuwaRegion(val wireValue: String, val label: String) {
    ASIA("Asia", "Asia"),
    AMERICA("America", "America"),
    EUROPE("Europe", "EU"),
    HMT("HMT", "HMT"),
    SEA("SEA", "SEA")
}

data class WuwaLauncherCredentials(
    val oauthCode: String,
    val playerId: String,
    val region: WuwaRegion
) {
    init {
        require(isValidOauthCode(oauthCode)) { "oauthCode tidak valid" }
        require(isValidPlayerId(playerId)) { "playerId harus berupa angka" }
    }

    companion object {
        private val OAUTH_CODE_PATTERN = Regex("^\\S{8,256}$")
        private val PLAYER_ID_PATTERN = Regex("^\\d{1,20}$")

        fun isValidOauthCode(value: String): Boolean = OAUTH_CODE_PATTERN.matches(value)

        fun isValidPlayerId(value: String): Boolean = PLAYER_ID_PATTERN.matches(value)
    }
}

data class WuwaPlayerData(
    val energy: Int,
    val maxEnergy: Int,
    val storeEnergy: Long?,
    val energyRecoverAtEpochMillis: Long?,
    val storeEnergyRecoverAtEpochMillis: Long?
)

sealed interface WuwaError {
    data class InvalidToken(val code: Int, val message: String) : WuwaError
    data class ServerRejected(val code: Int, val message: String) : WuwaError
    data class Retrying(val code: Int, val message: String) : WuwaError
    data object RateLimited : WuwaError
    data class MalformedResponse(val detail: String) : WuwaError
    data class Transport(val detail: String) : WuwaError
    data class Storage(val detail: String) : WuwaError
}

sealed interface WuwaResult<out T> {
    data class Success<T>(val value: T) : WuwaResult<T>
    data class Failure(val error: WuwaError) : WuwaResult<Nothing>
}
