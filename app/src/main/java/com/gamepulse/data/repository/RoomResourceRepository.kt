package com.gamepulse.data.repository

import android.database.sqlite.SQLiteException
import com.gamepulse.data.local.dao.ResourceSnapshotDao
import com.gamepulse.data.local.toDomainOrNull
import com.gamepulse.data.local.toEntity
import com.gamepulse.domain.model.DataError
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.repository.ResourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomResourceRepository(private val dao: ResourceSnapshotDao) : ResourceRepository {
    override fun observeAll(): Flow<List<ResourceSnapshot>> =
        dao.observeAll().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override fun observe(game: Game, resourceType: ResourceType): Flow<ResourceSnapshot?> =
        dao.observe(game.name, resourceType.name).map { it?.toDomainOrNull() }

    override suspend fun save(snapshot: ResourceSnapshot): Result<Unit> = try {
        dao.save(snapshot.toEntity())
        Result.success(Unit)
    } catch (e: IllegalArgumentException) {
        Result.failure(DataError.InvalidInput(e.message ?: "Invalid resource snapshot"))
    } catch (e: SQLiteException) {
        Result.failure(DataError.Local(e))
    }
}
