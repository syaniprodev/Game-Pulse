package com.gamepulse.domain.regeneration

import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.SystemClock
import com.gamepulse.domain.model.ResourceSnapshot
import java.time.Duration
import java.time.Instant

data class RegenerationState(
    val currentValue: Int,
    val maximumValue: Int,
    val progress: Float,
    val isFull: Boolean,
    val secondsToNextPoint: Long?,
    val secondsToFull: Long
)

class RegenerationCalculator(private val clock: Clock = SystemClock) {

    fun state(snapshot: ResourceSnapshot): RegenerationState = stateAt(snapshot, clock.now())

    fun secondsUntil(snapshot: ResourceSnapshot, threshold: Int): Long? =
        secondsUntilAt(snapshot, threshold, clock.now())

    fun stateAt(snapshot: ResourceSnapshot, now: Instant): RegenerationState {
        val intervalSeconds = snapshot.regenerationInterval.seconds
        val elapsedSeconds = Duration.between(snapshot.observedAt, now).seconds
        val gained = if (elapsedSeconds > 0) elapsedSeconds / intervalSeconds else 0L
        val currentValue = minOf(snapshot.maximumValue.toLong(), snapshot.currentValue + gained).toInt()
        val isFull = currentValue >= snapshot.maximumValue
        return RegenerationState(
            currentValue = currentValue,
            maximumValue = snapshot.maximumValue,
            progress = currentValue.toFloat() / snapshot.maximumValue,
            isFull = isFull,
            secondsToNextPoint = if (isFull) {
                null
            } else {
                secondsFromIntervals(snapshot.observedAt, gained + 1, intervalSeconds, now)
            },
            secondsToFull = if (isFull) {
                0L
            } else {
                secondsFromIntervals(
                    snapshot.observedAt,
                    (snapshot.maximumValue - snapshot.currentValue).toLong(),
                    intervalSeconds,
                    now
                )
            }
        )
    }

    fun secondsUntilAt(snapshot: ResourceSnapshot, threshold: Int, now: Instant): Long? {
        require(threshold >= 0) { "threshold must not be negative" }
        if (threshold > snapshot.maximumValue) return null
        val state = stateAt(snapshot, now)
        if (threshold <= state.currentValue) return 0L
        return secondsFromIntervals(
            snapshot.observedAt,
            (threshold - snapshot.currentValue).toLong(),
            snapshot.regenerationInterval.seconds,
            now
        )
    }
}

private fun secondsFromIntervals(anchor: Instant, intervals: Long, intervalSeconds: Long, now: Instant): Long {
    val target = anchor.plusSeconds(intervals * intervalSeconds)
    return Duration.between(now, target).seconds.coerceAtLeast(0L)
}
