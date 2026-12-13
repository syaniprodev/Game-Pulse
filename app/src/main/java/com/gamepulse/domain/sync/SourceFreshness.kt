package com.gamepulse.domain.sync

import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.SyncStatus
import java.time.Duration
import java.time.Instant

object SourceFreshness {
    // shortcut: fixed one-hour stale window; make it user-configurable when remote sync exists
    val DEFAULT_SYNCED_STALE_AFTER: Duration = Duration.ofHours(1)

    fun age(snapshot: ResourceSnapshot, now: Instant): Duration {
        val elapsed = Duration.between(snapshot.observedAt, now)
        return if (elapsed.isNegative) Duration.ZERO else elapsed
    }

    fun effectiveStatus(
        snapshot: ResourceSnapshot,
        now: Instant,
        staleAfter: Duration = DEFAULT_SYNCED_STALE_AFTER
    ): SyncStatus {
        require(!staleAfter.isNegative && !staleAfter.isZero) { "staleAfter must be positive" }
        return when {
            snapshot.syncStatus != SyncStatus.SYNCED -> snapshot.syncStatus
            age(snapshot, now) >= staleAfter -> SyncStatus.STALE
            else -> snapshot.syncStatus
        }
    }
}
