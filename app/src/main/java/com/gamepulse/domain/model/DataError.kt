package com.gamepulse.domain.model

sealed class DataError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidInput(message: String) : DataError(message)

    class Local(cause: Throwable) : DataError("Local storage error", cause)
}
