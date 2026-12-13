package com.gamepulse.core.validation

import org.junit.Assert.assertEquals
import org.junit.Test

class ManualEntryTest {

    @Test
    fun resourceValueAcceptsValueWithinMaximum() {
        assertEquals(
            ManualEntryResult.Valid(145),
            ManualEntryValidator.resourceValue("145", maximum = 200)
        )
        assertEquals(
            ManualEntryResult.Valid(0),
            ManualEntryValidator.resourceValue("0", maximum = 200)
        )
        assertEquals(
            ManualEntryResult.Valid(200),
            ManualEntryValidator.resourceValue(" 200 ", maximum = 200)
        )
    }

    @Test
    fun resourceValueRejectsBlankInput() {
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.Blank),
            ManualEntryValidator.resourceValue("   ", maximum = 200)
        )
    }

    @Test
    fun resourceValueRejectsNonNumericInput() {
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.NotANumber),
            ManualEntryValidator.resourceValue("12a", maximum = 200)
        )
    }

    @Test
    fun resourceValueRejectsOutOfRangeInput() {
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.OutOfRange(0, 200)),
            ManualEntryValidator.resourceValue("201", maximum = 200)
        )
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.OutOfRange(0, 200)),
            ManualEntryValidator.resourceValue("-1", maximum = 200)
        )
    }

    @Test
    fun timerMinutesMustBePositiveAndBounded() {
        assertEquals(ManualEntryResult.Valid(90), ManualEntryValidator.timerMinutes("90"))
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.OutOfRange(1, ManualEntryValidator.MAX_TIMER_MINUTES)),
            ManualEntryValidator.timerMinutes("0")
        )
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.OutOfRange(1, ManualEntryValidator.MAX_TIMER_MINUTES)),
            ManualEntryValidator.timerMinutes("${ManualEntryValidator.MAX_TIMER_MINUTES + 1}")
        )
    }

    @Test
    fun itemNameIsTrimmedAndBlankIsRejected() {
        assertEquals(ManualEntryResult.Valid("Inferno Tower"), ManualEntryValidator.itemName("  Inferno Tower "))
        assertEquals(
            ManualEntryResult.Invalid(ManualEntryError.Blank),
            ManualEntryValidator.itemName("   ")
        )
    }
}
