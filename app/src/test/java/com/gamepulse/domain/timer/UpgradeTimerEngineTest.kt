package com.gamepulse.domain.timer

import com.gamepulse.core.time.TestClock
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradeTimerEngineTest {

    private val startedAt: Instant = Instant.parse("2026-01-01T00:00:00Z")
    private val finishAt: Instant = startedAt.plus(Duration.ofHours(1))

    private fun timer(
        startedAt: Instant? = this.startedAt,
        finishAt: Instant = this.finishAt
    ) = UpgradeTimer(
        villageType = VillageType.HOME_VILLAGE,
        category = UpgradeCategory.BUILDER,
        itemName = "Inferno Tower",
        levelBefore = 5,
        levelTarget = 6,
        startedAt = startedAt,
        finishAt = finishAt,
        updatedAt = startedAt ?: finishAt,
        sourceId = "manual"
    )

    @Test
    fun remainingTimeIsDerivedFromFinishAt() {
        val state = UpgradeTimerEngine(TestClock(startedAt.plus(Duration.ofMinutes(15)))).state(timer())
            as UpgradeTimerState.Active
        assertEquals(Duration.ofMinutes(45), state.remaining)
        assertEquals(0.25f, state.progress ?: Float.NaN, 0.0001f)
    }

    @Test
    fun timerCompletesExactlyAtFinishAt() {
        val engine = UpgradeTimerEngine(TestClock(finishAt))
        assertEquals(UpgradeTimerState.Completed(finishAt), engine.state(timer()))
    }

    @Test
    fun timerStaysCompletedAfterFinish() {
        val engine = UpgradeTimerEngine(TestClock(finishAt.plusSeconds(3600)))
        assertEquals(UpgradeTimerState.Completed(finishAt), engine.state(timer()))
    }

    @Test
    fun progressUsesStartedAtWhenKnown() {
        val state = UpgradeTimerEngine(TestClock(startedAt.plus(Duration.ofMinutes(30)))).state(timer())
            as UpgradeTimerState.Active
        assertEquals(Duration.ofMinutes(30), state.remaining)
        assertEquals(0.5f, state.progress ?: Float.NaN, 0.0001f)
    }

    @Test
    fun progressIsUnknownWithoutStartedAt() {
        val state = UpgradeTimerEngine(TestClock(startedAt.plus(Duration.ofMinutes(30)))).state(timer(startedAt = null))
            as UpgradeTimerState.Active
        assertNull(state.progress)
        assertEquals(Duration.ofMinutes(30), state.remaining)
    }

    @Test
    fun clockMovedBeforeStartClampsProgressButKeepsAbsoluteRemaining() {
        val now = startedAt.minus(Duration.ofMinutes(10))
        val state = UpgradeTimerEngine(TestClock(now)).state(timer()) as UpgradeTimerState.Active
        assertEquals(Duration.ofMinutes(70), state.remaining)
        assertEquals(0f, state.progress ?: Float.NaN, 0.0001f)
    }

    @Test
    fun clockAheadCompletesTimer() {
        val engine = UpgradeTimerEngine(TestClock(finishAt.plusSeconds(1)))
        assertTrue(engine.state(timer()) is UpgradeTimerState.Completed)
    }

    @Test
    fun finishBeforeStartIsInvalid() {
        val engine = UpgradeTimerEngine(TestClock(startedAt))
        assertEquals(
            UpgradeTimerState.Invalid(TimerInvalidReason.FINISH_BEFORE_START),
            engine.state(timer(finishAt = startedAt.minusSeconds(1)))
        )
    }

    @Test
    fun zeroLengthTimerIsInvalid() {
        val engine = UpgradeTimerEngine(TestClock(startedAt))
        assertEquals(
            UpgradeTimerState.Invalid(TimerInvalidReason.ZERO_DURATION),
            engine.state(timer(finishAt = startedAt))
        )
    }

    @Test
    fun timezoneChangesDoNotAffectRemainingTime() {
        val now = startedAt.plus(Duration.ofMinutes(20))
        val utcState = UpgradeTimerEngine(TestClock(now)).state(timer())
        val sameInstantInJakarta = now.atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val shiftedState = UpgradeTimerEngine(TestClock(sameInstantInJakarta)).state(timer())
        assertEquals(utcState, shiftedState)
    }

    @Test
    fun persistedTimestampSurvivesRestart() {
        val persisted = timer()
        val afterRestart = UpgradeTimerEngine(TestClock(finishAt.minusSeconds(60))).state(persisted)
            as UpgradeTimerState.Active
        assertEquals(Duration.ofMinutes(1), afterRestart.remaining)
    }

    @Test
    fun invalidTimerFieldsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            UpgradeTimer(
                category = UpgradeCategory.BUILDER,
                itemName = " ",
                finishAt = finishAt,
                updatedAt = startedAt,
                sourceId = "manual"
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpgradeTimer(
                category = UpgradeCategory.BUILDER,
                itemName = "Inferno Tower",
                levelBefore = -1,
                finishAt = finishAt,
                updatedAt = startedAt,
                sourceId = "manual"
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpgradeTimer(
                category = UpgradeCategory.BUILDER,
                itemName = "Inferno Tower",
                finishAt = finishAt,
                updatedAt = startedAt,
                sourceId = ""
            )
        }
    }
}
