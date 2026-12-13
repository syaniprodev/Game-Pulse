package com.gamepulse.core.time

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {

    @Test
    fun formatsSecondsUnderOneMinute() {
        assertEquals("00:00:45", formatDuration(45))
    }

    @Test
    fun formatsHoursMinutesAndSeconds() {
        assertEquals("01:02:05", formatDuration(3_725))
    }

    @Test
    fun formatsDaysWhenPresent() {
        assertEquals("1d 01:00:00", formatDuration(90_000))
    }

    @Test
    fun negativeDurationsClampToZero() {
        assertEquals("00:00:00", formatDuration(-30))
    }
}
