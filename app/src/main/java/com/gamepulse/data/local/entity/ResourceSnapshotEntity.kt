package com.gamepulse.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "resource_snapshots",
    indices = [Index(value = ["game", "resourceType"], unique = true)]
)
data class ResourceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val game: String,
    val resourceType: String,
    val currentValue: Int,
    val maximumValue: Int,
    val observedAt: Long,
    val regenerationIntervalSeconds: Long,
    val sourceId: String,
    val syncStatus: String
)
