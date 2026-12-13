package com.gamepulse.domain.reminder

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.UpgradeCategory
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
    val triggerAt: Instant,
    val game: Game,
    val resourceType: ResourceType? = null,
    val thresholdPercent: Int? = null,
    val timerId: Long? = null
)

/**
 * Maps a stable reminder key to the 32-bit request code used by PendingIntent
 * and the notification id. Android requires the code to stay identical across
 * replans so a reminder replaces itself instead of duplicating.
 */
fun interface RequestCodeAllocator {
    fun codeFor(key: String): Int
}

/** Deterministic hash allocator: no persistence, so cross-key collisions are possible. */
object HashRequestCodeAllocator : RequestCodeAllocator {
    override fun codeFor(key: String): Int = key.hashCode() and 0x7fffffff
}

/** Sequential allocator for tests and in-process planning. */
class InMemoryRequestCodeAllocator(private val start: Int = 1) : RequestCodeAllocator {
    private val codes = LinkedHashMap<String, Int>()
    private var next = start

    override fun codeFor(key: String): Int = codes.getOrPut(key) {
        val code = next
        require(code in 1 until Int.MAX_VALUE) { "request code space exhausted" }
        next = code + 1
        code
    }
}

object ReminderPlanner {
    val DEFAULT_THRESHOLD_PERCENT: List<Int> = listOf(80, 90, 100)

    fun plan(
        snapshots: List<ResourceSnapshot>,
        timers: List<UpgradeTimer>,
        now: Instant,
        requestCodes: RequestCodeAllocator = HashRequestCodeAllocator
    ): List<PlannedReminder> = buildList {
        val calculator = RegenerationCalculator()
        snapshots.forEach { snapshot ->
            DEFAULT_THRESHOLD_PERCENT.forEach thresholdLoop@ { percent ->
                val threshold = snapshot.maximumValue * percent / 100
                val seconds = calculator.secondsUntilAt(snapshot, threshold, now) ?: return@thresholdLoop
                if (seconds <= 0L) return@thresholdLoop
                val key = "resource:${snapshot.game.name}:${snapshot.resourceType.name}:$percent"
                add(
                    PlannedReminder(
                        requestCode = requestCodes.codeFor(key),
                        key = key,
                        kind = ReminderKind.RESOURCE_THRESHOLD,
                        title = ReminderText.resourceTitle(snapshot.game, snapshot.resourceType, percent),
                        body = ReminderText.resourceBody(
                            snapshot.resourceType,
                            threshold,
                            snapshot.maximumValue,
                            percent
                        ),
                        triggerAt = now.plusSeconds(seconds),
                        game = snapshot.game,
                        resourceType = snapshot.resourceType,
                        thresholdPercent = percent
                    )
                )
            }
        }
        timers.forEach { timer ->
            if (timer.id == 0L || !timer.finishAt.isAfter(now)) return@forEach
            val key = "timer:${timer.id}"
            add(
                PlannedReminder(
                    requestCode = requestCodes.codeFor(key),
                    key = key,
                    kind = ReminderKind.TIMER_COMPLETE,
                    title = ReminderText.timerTitle(timer.category),
                    body = ReminderText.timerBody(timer),
                    triggerAt = timer.finishAt,
                    game = Game.CLASH_OF_CLANS,
                    timerId = timer.id
                )
            )
        }
    }.distinctBy { it.requestCode }
}

object ReminderText {
    fun resourceTitle(game: Game, type: ResourceType, percent: Int): String =
        "${game.label()}: ${type.label()} $percent%"

    fun resourceBody(type: ResourceType, threshold: Int, maximum: Int, percent: Int): String {
        val label = type.label()
        return if (percent == 100) {
            "$label is full ($maximum/$maximum)."
        } else {
            "$label reached $threshold/$maximum."
        }
    }

    fun timerTitle(category: UpgradeCategory): String = when (category) {
        UpgradeCategory.BUILDER -> "Clash of Clans: builder ready"
        UpgradeCategory.LABORATORY -> "Clash of Clans: research complete"
        UpgradeCategory.PET_HOUSE -> "Clash of Clans: pet upgrade complete"
        UpgradeCategory.MASTER_BUILDER -> "Clash of Clans: Master Builder ready"
        UpgradeCategory.STAR_LABORATORY -> "Clash of Clans: Star Lab research complete"
        UpgradeCategory.OTHER -> "Clash of Clans: upgrade complete"
    }

    fun timerBody(timer: UpgradeTimer): String = when (timer.category) {
        UpgradeCategory.BUILDER -> "${timer.itemName} finished. A builder is available."
        UpgradeCategory.LABORATORY -> "${timer.itemName} research finished."
        UpgradeCategory.PET_HOUSE -> "${timer.itemName} upgrade finished."
        UpgradeCategory.MASTER_BUILDER -> "${timer.itemName} finished. The Master Builder is available."
        UpgradeCategory.STAR_LABORATORY -> "${timer.itemName} research finished."
        UpgradeCategory.OTHER -> "${timer.itemName} finished."
    }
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
