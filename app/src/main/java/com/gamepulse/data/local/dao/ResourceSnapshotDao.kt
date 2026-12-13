package com.gamepulse.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ResourceSnapshotDao {
    @Query("SELECT * FROM resource_snapshots ORDER BY game, resourceType")
    abstract fun observeAll(): Flow<List<ResourceSnapshotEntity>>

    @Query("SELECT * FROM resource_snapshots ORDER BY game, resourceType")
    abstract suspend fun getAll(): List<ResourceSnapshotEntity>

    @Query("SELECT * FROM resource_snapshots WHERE game = :game AND resourceType = :resourceType LIMIT 1")
    abstract fun observe(game: String, resourceType: String): Flow<ResourceSnapshotEntity?>

    @Query("SELECT * FROM resource_snapshots WHERE game = :game AND resourceType = :resourceType LIMIT 1")
    abstract suspend fun find(game: String, resourceType: String): ResourceSnapshotEntity?

    @Insert
    abstract suspend fun insert(entity: ResourceSnapshotEntity): Long

    @Update
    abstract suspend fun update(entity: ResourceSnapshotEntity)

    @Delete
    abstract suspend fun delete(entity: ResourceSnapshotEntity)

    @Transaction
    open suspend fun save(entity: ResourceSnapshotEntity): Long {
        val existing = find(entity.game, entity.resourceType)
        return if (existing == null) {
            insert(entity)
        } else {
            update(entity.copy(id = existing.id))
            existing.id
        }
    }
}
