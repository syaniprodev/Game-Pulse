package com.gamepulse.core.time

import java.time.Duration
import java.time.Instant

class TestClock(private var current: Instant) : Clock {
    override fun now(): Instant = current

    fun advanceBy(duration: Duration) {
        current = current.plus(duration)
    }

    fun setTo(instant: Instant) {
        current = instant
    }
}
