package com.gamepulse.ui.model

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.regeneration.RegenerationCalculator
import com.gamepulse.domain.regeneration.RegenerationState
import com.gamepulse.domain.sync.SourceFreshness
import com.gamepulse.domain.timer.UpgradeTimerEngine
import com.gamepulse.domain.timer.UpgradeTimerState
import java.time.Duration
import java.time.Instant

internal data class HomeResource(
    val snapshot: ResourceSnapshot,
    val value: RegenerationState,
    val status: SyncStatus
)

internal data class NextFinish(val timer: UpgradeTimer, val remaining: Duration)

internal data class HomeOverview(
    val resin: HomeResource?,
    val waveplate: HomeResource?,
    val crystal: ResourceSnapshot?,
    val homeActive: Int,
    val baseActive: Int,
    val nextFinish: NextFinish?
)

private val regeneration = RegenerationCalculator()
private val timerEngine = UpgradeTimerEngine()

internal fun homeOverview(
    snapshots: List<ResourceSnapshot>,
    timers: List<UpgradeTimer>,
    now: Instant
): HomeOverview {
    fun snapshot(game: Game, type: ResourceType) = snapshots.firstOrNull {
        it.game == game && it.resourceType == type
    }

    fun ResourceSnapshot.project() = HomeResource(
        this, regeneration.stateAt(this, now), SourceFreshness.effectiveStatus(this, now)
    )

    var homeActive = 0
    var baseActive = 0
    var next: NextFinish? = null
    for (timer in timers) {
        val village = timer.villageType ?: continue
        val active = timerEngine.stateAt(timer, now) as? UpgradeTimerState.Active ?: continue
        when (village) {
            VillageType.HOME_VILLAGE -> homeActive++
            VillageType.BUILDER_BASE -> baseActive++
        }
        if (next == null || active.remaining < next.remaining) {
            next = NextFinish(timer, active.remaining)
        }
    }

    return HomeOverview(
        resin = snapshot(Game.GENSHIN, ResourceType.ORIGINAL_RESIN)?.project(),
        waveplate = snapshot(Game.WUTHERING_WAVES, ResourceType.WAVEPLATE)?.project(),
        // Crystal has no verified regeneration rule. Keep the last observation intact.
        crystal = snapshot(Game.WUTHERING_WAVES, ResourceType.WAVEPLATE_CRYSTAL),
        homeActive = homeActive,
        baseActive = baseActive,
        nextFinish = next
    )
}
