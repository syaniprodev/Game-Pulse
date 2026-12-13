package com.gamepulse.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UpgradeTimerDao {
    @Query("SELECT * FROM upgrade_timers ORDER BY finishAt")
    abstract fun observeAll(): Flow<List<UpgradeTimerEntity>>

    @Query("SELECT * FROM upgrade_timers ORDER BY finishAt")
    abstract suspend fun getAll(): List<UpgradeTimerEntity>

    @Query("SELECT * FROM upgrade_timers WHERE villageType = :villageType ORDER BY finishAt")
    abstract fun observeVillage(villageType: String): Flow<List<UpgradeTimerEntity>>

    @Query(
        """
        SELECT * FROM upgrade_timers
        WHERE villageType IS :villageType AND category = :category AND itemName = :itemName
        LIMIT 1
        """
    )
    abstract suspend fun find(villageType: String?, category: String, itemName: String): UpgradeTimerEntity?

    @Insert
    abstract suspend fun insert(entity: UpgradeTimerEntity): Long

    @Insert
    abstract suspend fun insertAll(entities: List<UpgradeTimerEntity>)

    @Update
    abstract suspend fun update(entity: UpgradeTimerEntity)

    @Query("DELETE FROM upgrade_timers WHERE sourceId = :sourceId")
    abstract suspend fun deleteBySource(sourceId: String)

    @Query("UPDATE upgrade_timers SET finishAt = :finishAt, updatedAt = :updatedAt WHERE id = :id")
    abstract suspend fun updateFinishAt(id: Long, finishAt: Long, updatedAt: Long)

    @Query("DELETE FROM upgrade_timers WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Transaction
    open suspend fun replaceBySource(sourceId: String, entities: List<UpgradeTimerEntity>) {
        deleteBySource(sourceId)
        if (entities.isNotEmpty()) insertAll(entities)
    }

    @Transaction
    open suspend fun save(entity: UpgradeTimerEntity): Long {
        val existing = find(entity.villageType, entity.category, entity.itemName)
        return if (existing == null) {
            insert(entity)
        } else {
            update(entity.copy(id = existing.id))
            existing.id
        }
    }
}
