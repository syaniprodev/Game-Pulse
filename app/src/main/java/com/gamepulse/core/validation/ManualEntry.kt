package com.gamepulse.core.validation

sealed interface ManualEntryError {
    data object Blank : ManualEntryError

    data object NotANumber : ManualEntryError

    data class OutOfRange(val minimum: Int, val maximum: Int) : ManualEntryError
}

sealed interface ManualEntryResult<out T> {
    data class Valid<T>(val value: T) : ManualEntryResult<T>

    data class Invalid(val error: ManualEntryError) : ManualEntryResult<Nothing>
}

object ManualEntryValidator {
    const val MAX_TIMER_MINUTES: Int = 60 * 24 * 30

    fun resourceValue(raw: String, maximum: Int): ManualEntryResult<Int> {
        require(maximum > 0) { "maximum must be positive" }
        return boundedInt(raw, minimum = 0, maximum = maximum)
    }

    fun timerMinutes(raw: String): ManualEntryResult<Int> =
        boundedInt(raw, minimum = 1, maximum = MAX_TIMER_MINUTES)

    fun itemName(raw: String): ManualEntryResult<String> =
        if (raw.isBlank()) {
            ManualEntryResult.Invalid(ManualEntryError.Blank)
        } else {
            ManualEntryResult.Valid(raw.trim())
        }

    private fun boundedInt(raw: String, minimum: Int, maximum: Int): ManualEntryResult<Int> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ManualEntryResult.Invalid(ManualEntryError.Blank)
        val value = trimmed.toIntOrNull() ?: return ManualEntryResult.Invalid(ManualEntryError.NotANumber)
        if (value < minimum || value > maximum) {
            return ManualEntryResult.Invalid(ManualEntryError.OutOfRange(minimum, maximum))
        }
        return ManualEntryResult.Valid(value)
    }
}
