package com.gamepulse.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "upgrade_timers",
    indices = [Index(value = ["villageType", "category", "itemName"], unique = true)]
)
data class UpgradeTimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: String?,
    val villageType: String?,
    val category: String,
    val itemName: String,
    val levelBefore: Int?,
    val levelTarget: Int?,
    val startedAt: Long?,
    val finishAt: Long,
    val importedAt: Long?,
    val updatedAt: Long,
    val sourceId: String,
    val confidence: String
)
