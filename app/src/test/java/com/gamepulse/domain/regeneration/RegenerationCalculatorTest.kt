package com.gamepulse.domain.regeneration

import com.gamepulse.core.time.TestClock
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RegenerationCalculatorTest {

    private val observedAt: Instant = Instant.parse("2026-01-01T00:00:00Z")
    private val defaultInterval: Duration = Duration.ofMinutes(1)

    private fun snapshot(
        current: Int = 4,
        maximum: Int = 10,
        interval: Duration = defaultInterval
    ) = ResourceSnapshot(
        game = Game.GENSHIN,
        resourceType = ResourceType.ORIGINAL_RESIN,
        currentValue = current,
        maximumValue = maximum,
        observedAt = observedAt,
        regenerationInterval = interval,
        sourceId = "manual",
        syncStatus = SyncStatus.MANUAL
    )

    private fun calculatorAt(now: Instant) = RegenerationCalculator(TestClock(now))

    @Test
    fun noTimeElapsedKeepsObservedValue() {
        val state = calculatorAt(observedAt).state(snapshot())
        assertEquals(4, state.currentValue)
        assertEquals(60L, state.secondsToNextPoint)
        assertEquals(360L, state.secondsToFull)
    }

    @Test
    fun regeneratesOnePointPerWholeInterval() {
        val state = calculatorAt(observedAt.plusSeconds(60)).state(snapshot())
        assertEquals(5, state.currentValue)
        assertEquals(60L, state.secondsToNextPoint)
        assertEquals(300L, state.secondsToFull)
    }

    @Test
    fun partialIntervalDoesNotGrantPoint() {
        val state = calculatorAt(observedAt.plusSeconds(59)).state(snapshot())
        assertEquals(4, state.currentValue)
        assertEquals(1L, state.secondsToNextPoint)
        assertEquals(301L, state.secondsToFull)
    }

    @Test
    fun capsAtMaximum() {
        val state = calculatorAt(observedAt.plusSeconds(100_000)).state(snapshot())
        assertEquals(10, state.currentValue)
        assertTrue(state.isFull)
        assertEquals(1f, state.progress, 0.0001f)
        assertNull(state.secondsToNextPoint)
        assertEquals(0L, state.secondsToFull)
    }

    @Test
    fun fullResourceReportsNoNextPoint() {
        val state = calculatorAt(observedAt.plusSeconds(30)).state(snapshot(current = 10))
        assertTrue(state.isFull)
        assertNull(state.secondsToNextPoint)
        assertEquals(0L, state.secondsToFull)
    }

    @Test
    fun thresholdEtaCountsIntervalsFromObservation() {
        assertEquals(150L, calculatorAt(observedAt.plusSeconds(30)).secondsUntil(snapshot(), threshold = 7))
    }

    @Test
    fun thresholdAlreadyReachedReturnsZero() {
        assertEquals(0L, calculatorAt(observedAt.plusSeconds(30)).secondsUntil(snapshot(), threshold = 4))
        assertEquals(0L, calculatorAt(observedAt.plusSeconds(90)).secondsUntil(snapshot(), threshold = 5))
    }

    @Test
    fun thresholdAtMaximumMatchesTimeToFull() {
        val now = observedAt.plusSeconds(90)
        val calculator = calculatorAt(now)
        val current = snapshot()
        assertEquals(
            calculator.stateAt(current, now).secondsToFull,
            calculator.secondsUntil(current, threshold = 10)
        )
    }

    @Test
    fun zeroThresholdIsAlreadyReached() {
        assertEquals(0L, calculatorAt(observedAt).secondsUntil(snapshot(), threshold = 0))
    }

    @Test
    fun thresholdAboveMaximumIsUnreachable() {
        assertNull(calculatorAt(observedAt).secondsUntil(snapshot(), threshold = 11))
    }

    @Test
    fun negativeThresholdIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            calculatorAt(observedAt).secondsUntil(snapshot(), threshold = -1)
        }
    }

    @Test
    fun clockMovingBackwardsDoesNotGrantOrRemoveProgress() {
        val state = calculatorAt(observedAt.minusSeconds(120)).state(snapshot())
        assertEquals(4, state.currentValue)
        assertEquals(180L, state.secondsToNextPoint)
        assertEquals(480L, state.secondsToFull)
    }

    @Test
    fun thresholdEtaAccountsForBackwardClock() {
        assertEquals(300L, calculatorAt(observedAt.minusSeconds(120)).secondsUntil(snapshot(), threshold = 7))
    }

    @Test
    fun invalidSnapshotsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { snapshot(current = -1) }
        assertThrows(IllegalArgumentException::class.java) { snapshot(current = 11) }
        assertThrows(IllegalArgumentException::class.java) { snapshot(maximum = 0) }
        assertThrows(IllegalArgumentException::class.java) { snapshot(interval = Duration.ZERO) }
        assertThrows(IllegalArgumentException::class.java) { snapshot(interval = Duration.ofMillis(500)) }
        assertThrows(IllegalArgumentException::class.java) {
            ResourceSnapshot(
                game = Game.GENSHIN,
                resourceType = ResourceType.ORIGINAL_RESIN,
                currentValue = 1,
                maximumValue = 10,
                observedAt = observedAt,
                regenerationInterval = defaultInterval,
                sourceId = " "
            )
        }
    }

    @Test
    fun injectedClockDrivesTheState() {
        val clock = TestClock(observedAt)
        val calculator = RegenerationCalculator(clock)
        assertEquals(4, calculator.state(snapshot()).currentValue)
        clock.advanceBy(Duration.ofMinutes(2))
        assertEquals(6, calculator.state(snapshot()).currentValue)
    }
}
