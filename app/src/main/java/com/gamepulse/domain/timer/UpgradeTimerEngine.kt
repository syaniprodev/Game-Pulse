package com.gamepulse.domain.timer

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.UpgradeTimer
import java.time.Duration
import java.time.Instant

sealed interface UpgradeTimerState {
    data class Active(val remaining: Duration, val progress: Float?) : UpgradeTimerState

    data class Completed(val completedAt: Instant) : UpgradeTimerState

    data class Invalid(val reason: TimerInvalidReason) : UpgradeTimerState
}

enum class TimerInvalidReason {
    FINISH_BEFORE_START,
    ZERO_DURATION
}

class UpgradeTimerEngine(private val clock: Clock = SystemClock) {

    fun state(timer: UpgradeTimer): UpgradeTimerState = stateAt(timer, clock.now())

    fun stateAt(timer: UpgradeTimer, now: Instant): UpgradeTimerState {
        val startedAt = timer.startedAt
        if (startedAt != null) {
            if (timer.finishAt.isBefore(startedAt)) {
                return UpgradeTimerState.Invalid(TimerInvalidReason.FINISH_BEFORE_START)
            }
            if (timer.finishAt == startedAt) {
                return UpgradeTimerState.Invalid(TimerInvalidReason.ZERO_DURATION)
            }
        }
        val remaining = Duration.between(now, timer.finishAt)
        if (remaining <= Duration.ZERO) {
            return UpgradeTimerState.Completed(timer.finishAt)
        }
        val progress = startedAt?.let { start ->
            val totalMillis = Duration.between(start, timer.finishAt).toMillis()
            val elapsedMillis = Duration.between(start, now).toMillis()
            (elapsedMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
        }
        return UpgradeTimerState.Active(remaining, progress)
    }
}
