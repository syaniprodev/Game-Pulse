package com.gamepulse.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.gamepulse.data.local.dao.ResourceSnapshotDao
import com.gamepulse.data.local.dao.UpgradeTimerDao
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity

@Database(
    entities = [ResourceSnapshotEntity::class, UpgradeTimerEntity::class],
    version = 1,
    exportSchema = true
)
abstract class GamePulseDatabase : RoomDatabase() {
    abstract fun resourceSnapshotDao(): ResourceSnapshotDao

    abstract fun upgradeTimerDao(): UpgradeTimerDao
}
