package com.gamepulse.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.data.SavedAccent
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.SettingsRepository
import com.gamepulse.data.local.GamePulseDatabase
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRoundTripIntegrationTest {
    private lateinit var context: Context
    private lateinit var database: GamePulseDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var backup: BackupRepository
    private lateinit var backupFile: File

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GamePulseDatabase::class.java).build()
        settings = SettingsRepository(context)
        settings.restore(SavedSettings())
        backup = BackupRepository(context, database, settings)
        backupFile = File(context.cacheDir, "backup-${System.nanoTime()}.json")
    }

    @After
    fun tearDown() {
        runBlocking {
            settings.restore(SavedSettings())
            database.close()
            backupFile.delete()
        }
    }

    @Test
    fun exportThenRestoreRecoversDatabaseAndSettings() = runBlocking {
        database.resourceSnapshotDao().save(snapshot())
        database.upgradeTimerDao().save(timer())
        settings.setGlassMode("FULL")
        settings.setAccent("Genshin", "#E8B65C", "#D88C42")

        assertTrue(backup.export(Uri.fromFile(backupFile)).isSuccess)
        assertTrue(backupFile.length() > 0)

        clearLocalData()

        val result = backup.restore(Uri.fromFile(backupFile))
        assertTrue(result.isSuccess)
        assertEquals(BackupRestoreResult(snapshots = 1, timers = 1), result.getOrNull())

        val snapshots = database.resourceSnapshotDao().getAll()
        assertEquals(1, snapshots.size)
        assertEquals(120, snapshots.single().currentValue)
        assertEquals(1, database.upgradeTimerDao().getAll().size)

        val restored = settings.settings.first()
        assertEquals("FULL", restored.glassMode)
        assertEquals(SavedAccent("#E8B65C", "#D88C42"), restored.accents["Genshin"])
    }

    @Test
    fun restoreKeepsOtherKeysAndOverwritesMatchingKeys() = runBlocking {
        database.resourceSnapshotDao().save(snapshot())
        assertTrue(backup.export(Uri.fromFile(backupFile)).isSuccess)

        database.resourceSnapshotDao().save(snapshot(game = "WUTHERING_WAVES", resourceType = "WAVEPLATE", currentValue = 42))
        database.resourceSnapshotDao().save(snapshot(currentValue = 1, observedAt = 9_999))

        assertTrue(backup.restore(Uri.fromFile(backupFile)).isSuccess)

        val rows = database.resourceSnapshotDao().getAll()
        assertEquals(2, rows.size)
        val genshin = rows.single { it.game == "GENSHIN" }
        assertEquals(120, genshin.currentValue)
        assertEquals(1_700_000_000_000L, genshin.observedAt)
        assertEquals(42, rows.single { it.game == "WUTHERING_WAVES" }.currentValue)
    }

    @Test
    fun malformedBackupLeavesLocalDataUnchanged() = runBlocking {
        database.resourceSnapshotDao().save(snapshot())
        settings.setGlassMode("MINIMAL")
        backupFile.writeText("{ not a backup")

        val result = backup.restore(Uri.fromFile(backupFile))
        assertTrue(result.isFailure)

        assertEquals(1, database.resourceSnapshotDao().getAll().size)
        assertEquals("MINIMAL", settings.settings.first().glassMode)
    }

    private suspend fun clearLocalData() {
        val snapshotDao = database.resourceSnapshotDao()
        snapshotDao.getAll().forEach { snapshotDao.delete(it) }
        val timerDao = database.upgradeTimerDao()
        timerDao.getAll().forEach { timerDao.deleteById(it.id) }
        settings.restore(SavedSettings())
    }

    private fun snapshot(
        game: String = "GENSHIN",
        resourceType: String = "ORIGINAL_RESIN",
        currentValue: Int = 120,
        observedAt: Long = 1_700_000_000_000
    ) = ResourceSnapshotEntity(
        id = 0,
        game = game,
        resourceType = resourceType,
        currentValue = currentValue,
        maximumValue = 200,
        observedAt = observedAt,
        regenerationIntervalSeconds = 480,
        sourceId = "manual",
        syncStatus = "MANUAL"
    )

    private fun timer() = UpgradeTimerEntity(
        id = 0,
        accountId = null,
        villageType = "HOME_VILLAGE",
        category = "PET_HOUSE",
        itemName = "Pet House",
        levelBefore = 3,
        levelTarget = 4,
        startedAt = null,
        finishAt = 1_700_003_600_000,
        importedAt = null,
        updatedAt = 1_700_000_100_000,
        sourceId = "manual",
        confidence = "HIGH"
    )
}
