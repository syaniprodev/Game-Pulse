package com.gamepulse.domain.repository

import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import java.time.Instant
import kotlinx.coroutines.flow.Flow

interface UpgradeTimerRepository {
    fun observeAll(): Flow<List<UpgradeTimer>>

    fun observeVillage(villageType: VillageType): Flow<List<UpgradeTimer>>

    suspend fun save(timer: UpgradeTimer): Result<Long>

    suspend fun updateFinishAt(id: Long, finishAt: Instant, updatedAt: Instant): Result<Unit>

    suspend fun replaceBySource(sourceId: String, timers: List<UpgradeTimer>): Result<Unit>

    suspend fun delete(id: Long): Result<Unit>
}
