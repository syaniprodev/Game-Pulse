package com.gamepulse.ui

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.ui.model.homeOverview
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeOverviewTest {
    private val now = Instant.parse("2026-12-14T12:00:00Z")
    private val resin = GameMechanics.GenshinResin.snapshot(
        199, now.minusSeconds(3600), "hoyolab", SyncStatus.SYNCED
    ).copy(maximumValue = 210)
    private val waveplate = GameMechanics.WuwaWaveplate.snapshot(
        239, now.minusSeconds(360), "manual", SyncStatus.MANUAL
    )

    @Test
    fun emptyAndMismatchedRowsDoNotSupplyValues() {
        val state = homeOverview(
            listOf(resin.copy(game = Game.WUTHERING_WAVES), waveplate.copy(game = Game.GENSHIN)),
            emptyList(), now
        )
        assertNull(state.resin)
        assertNull(state.waveplate)
        assertNull(state.crystal)
        assertNull(state.nextFinish)
    }

    @Test
    fun projectsStoredCapAndElapsedIntervalsWithIndependentFreshness() {
        val state = homeOverview(listOf(waveplate, resin), emptyList(), now)
        val original = requireNotNull(state.resin)
        assertEquals(resin, original.snapshot)
        assertEquals(206, original.value.currentValue)
        assertEquals(210, original.value.maximumValue)
        assertEquals(1680L, original.value.secondsToFull)
        assertEquals(SyncStatus.STALE, original.status)
        assertEquals(240, state.waveplate?.value?.currentValue)
        assertEquals(0L, state.waveplate?.value?.secondsToFull)
        assertEquals(SyncStatus.MANUAL, state.waveplate?.status)
        assertNull(state.crystal)
    }

    @Test
    fun crystalIsAnIndependentObservationEvenWithoutWaveplate() {
        val crystal = waveplate.copy(resourceType = ResourceType.WAVEPLATE_CRYSTAL, currentValue = 0)
        val offline = resin.copy(syncStatus = SyncStatus.OFFLINE)
        val state = homeOverview(listOf(crystal, offline), emptyList(), now)
        assertEquals(crystal, state.crystal)
        assertNull(state.waveplate)
        assertEquals(SyncStatus.OFFLINE, state.resin?.status)
    }

    @Test
    fun countsActiveTimersPerVillageAndAdvancesAtTheExactFinish() {
        val home = UpgradeTimer(
            villageType = VillageType.HOME_VILLAGE, category = UpgradeCategory.PET_HOUSE,
            itemName = "Pet", finishAt = now.plusSeconds(90), updatedAt = now, sourceId = "manual"
        )
        val base = home.copy(
            villageType = VillageType.BUILDER_BASE, category = UpgradeCategory.STAR_LABORATORY,
            itemName = "Research", finishAt = now.plusSeconds(30), sourceId = "coc-export",
            importedAt = now.minusSeconds(60)
        )
        val timers = listOf(
            home, home.copy(itemName = "Lab", category = UpgradeCategory.LABORATORY), base,
            home.copy(finishAt = now), home.copy(startedAt = now.plusSeconds(120)),
            home.copy(category = UpgradeCategory.OTHER, villageType = null, finishAt = now.plusSeconds(1))
        )
        val state = homeOverview(emptyList(), timers, now)
        assertEquals(2, state.homeActive)
        assertEquals(1, state.baseActive)
        assertEquals(base, state.nextFinish?.timer)
        assertEquals(30L, state.nextFinish?.remaining?.seconds)

        val later = homeOverview(emptyList(), timers, base.finishAt)
        assertEquals(0, later.baseActive)
        assertEquals(home.finishAt, later.nextFinish?.timer?.finishAt)
        assertEquals(60L, later.nextFinish?.remaining?.seconds)
        assertNull(homeOverview(emptyList(), timers, home.finishAt).nextFinish)
    }
}
