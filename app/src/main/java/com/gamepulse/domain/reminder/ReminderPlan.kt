package com.gamepulse.domain.reminder

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.regeneration.RegenerationCalculator
import java.time.Instant

enum class ReminderKind {
    RESOURCE_THRESHOLD,
    TIMER_COMPLETE
}

data class PlannedReminder(
    val requestCode: Int,
    val key: String,
    val kind: ReminderKind,
    val title: String,
    val body: String,
    val triggerAt: Instant
)

object ReminderPlanner {
    val DEFAULT_THRESHOLD_PERCENT: List<Int> = listOf(80, 90, 100)

    fun plan(
        snapshots: List<ResourceSnapshot>,
        timers: List<UpgradeTimer>,
        now: Instant
    ): List<PlannedReminder> = buildList {
        val calculator = RegenerationCalculator()
        snapshots.forEach { snapshot ->
            DEFAULT_THRESHOLD_PERCENT.forEach thresholdLoop@ { percent ->
                val threshold = snapshot.maximumValue * percent / 100
                val seconds = calculator.secondsUntilAt(snapshot, threshold, now) ?: return@thresholdLoop
                if (seconds <= 0L) return@thresholdLoop
                val key = "resource:${snapshot.game.name}:${snapshot.resourceType.name}:$percent"
                val label = snapshot.resourceType.label()
                add(
                    PlannedReminder(
                        requestCode = stableRequestCode(key),
                        key = key,
                        kind = ReminderKind.RESOURCE_THRESHOLD,
                        title = "${snapshot.game.label()}: $label $percent%",
                        body = if (percent == 100) {
                            "$label is full ($threshold/${snapshot.maximumValue})."
                        } else {
                            "$label reached $threshold/${snapshot.maximumValue}."
                        },
                        triggerAt = now.plusSeconds(seconds)
                    )
                )
            }
        }
        timers.forEach { timer ->
            if (timer.id == 0L || !timer.finishAt.isAfter(now)) return@forEach
            val key = "timer:${timer.id}"
            add(
                PlannedReminder(
                    requestCode = stableRequestCode(key),
                    key = key,
                    kind = ReminderKind.TIMER_COMPLETE,
                    title = "Clash of Clans: upgrade complete",
                    body = "${timer.itemName} finished.",
                    triggerAt = timer.finishAt
                )
            )
        }
    }.distinctBy { it.requestCode }

    // shortcut: 32-bit hash identity, upgrade to a persisted id map if a real collision ever appears
    private fun stableRequestCode(key: String): Int = key.hashCode() and 0x7fffffff
}

private fun Game.label(): String = when (this) {
    Game.GENSHIN -> "Genshin Impact"
    Game.WUTHERING_WAVES -> "Wuthering Waves"
    Game.CLASH_OF_CLANS -> "Clash of Clans"
}

private fun ResourceType.label(): String = when (this) {
    ResourceType.ORIGINAL_RESIN -> "Resin"
    ResourceType.WAVEPLATE -> "Waveplate"
    ResourceType.WAVEPLATE_CRYSTAL -> "Waveplate Crystal"
}
