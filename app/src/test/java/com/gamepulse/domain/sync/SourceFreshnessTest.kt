package com.gamepulse.domain.sync

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceFreshnessTest {

    private val observedAt: Instant = Instant.parse("2026-01-01T00:00:00Z")

    private fun snapshot(syncStatus: SyncStatus) = ResourceSnapshot(
        game = Game.GENSHIN,
        resourceType = ResourceType.ORIGINAL_RESIN,
        currentValue = 100,
        maximumValue = 200,
        observedAt = observedAt,
        regenerationInterval = Duration.ofMinutes(8),
        sourceId = "test",
        syncStatus = syncStatus
    )

    @Test
    fun ageIsClampedWhenNowIsBeforeObservation() {
        assertEquals(Duration.ZERO, SourceFreshness.age(snapshot(SyncStatus.MANUAL), observedAt.minusSeconds(60)))
    }

    @Test
    fun syncedSnapshotBecomesStaleAtThreshold() {
        val staleAfter = Duration.ofMinutes(30)
        assertEquals(
            SyncStatus.SYNCED,
            SourceFreshness.effectiveStatus(
                snapshot(SyncStatus.SYNCED),
                observedAt.plus(staleAfter).minusSeconds(1),
                staleAfter
            )
        )
        assertEquals(
            SyncStatus.STALE,
            SourceFreshness.effectiveStatus(snapshot(SyncStatus.SYNCED), observedAt.plus(staleAfter), staleAfter)
        )
    }

    @Test
    fun manualSnapshotKeepsManualStatus() {
        assertEquals(
            SyncStatus.MANUAL,
            SourceFreshness.effectiveStatus(snapshot(SyncStatus.MANUAL), observedAt.plus(Duration.ofDays(2)))
        )
    }

    @Test
    fun offlineSnapshotIsNotRelabelledStale() {
        assertEquals(
            SyncStatus.OFFLINE,
            SourceFreshness.effectiveStatus(snapshot(SyncStatus.OFFLINE), observedAt.plus(Duration.ofDays(2)))
        )
    }
}
