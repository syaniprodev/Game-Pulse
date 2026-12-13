package com.gamepulse.data.repository

import android.database.sqlite.SQLiteException
import com.gamepulse.data.local.dao.UpgradeTimerDao
import com.gamepulse.data.local.toDomainOrNull
import com.gamepulse.data.local.toEntity
import com.gamepulse.domain.model.DataError
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.repository.UpgradeTimerRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomUpgradeTimerRepository(private val dao: UpgradeTimerDao) : UpgradeTimerRepository {
    override fun observeAll(): Flow<List<UpgradeTimer>> =
        dao.observeAll().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override fun observeVillage(villageType: VillageType): Flow<List<UpgradeTimer>> =
        dao.observeVillage(villageType.name).map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override suspend fun save(timer: UpgradeTimer): Result<Long> = try {
        Result.success(dao.save(timer.toEntity()))
    } catch (e: IllegalArgumentException) {
        Result.failure(DataError.InvalidInput(e.message ?: "Invalid upgrade timer"))
    } catch (e: SQLiteException) {
        Result.failure(DataError.Local(e))
    }

    override suspend fun updateFinishAt(id: Long, finishAt: Instant, updatedAt: Instant): Result<Unit> = try {
        dao.updateFinishAt(id, finishAt.toEpochMilli(), updatedAt.toEpochMilli())
        Result.success(Unit)
    } catch (e: SQLiteException) {
        Result.failure(DataError.Local(e))
    }

    override suspend fun replaceBySource(sourceId: String, timers: List<UpgradeTimer>): Result<Unit> = try {
        dao.replaceBySource(sourceId, timers.map { it.toEntity() })
        Result.success(Unit)
    } catch (e: IllegalArgumentException) {
        Result.failure(DataError.InvalidInput(e.message ?: "Invalid upgrade timer"))
    } catch (e: SQLiteException) {
        Result.failure(DataError.Local(e))
    }

    override suspend fun delete(id: Long): Result<Unit> = try {
        dao.deleteById(id)
        Result.success(Unit)
    } catch (e: SQLiteException) {
        Result.failure(DataError.Local(e))
    }
}
