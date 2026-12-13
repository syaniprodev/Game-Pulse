package com.gamepulse.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomIntegrationTest {
    private lateinit var database: GamePulseDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GamePulseDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun snapshotSaveUpsertsOnNaturalKey() = runBlocking {
        val dao = database.resourceSnapshotDao()
        val rowId = dao.save(snapshot(currentValue = 100, observedAt = 1_000))
        dao.save(snapshot(currentValue = 160, observedAt = 2_000))

        val rows = dao.getAll()
        assertEquals(1, rows.size)
        assertEquals(rowId, rows.single().id)
        assertEquals(160, rows.single().currentValue)
        assertEquals(2_000L, rows.single().observedAt)
    }

    @Test
    fun snapshotFlowEmitsPersistedRows() = runBlocking {
        val dao = database.resourceSnapshotDao()
        dao.save(snapshot())

        val observed = dao.observeAll().first()
        assertEquals(listOf("GENSHIN/ORIGINAL_RESIN"), observed.map { "${it.game}/${it.resourceType}" })
    }

    @Test
    fun timerSaveUpsertsByVillageCategoryAndName() = runBlocking {
        val dao = database.upgradeTimerDao()
        val rowId = dao.save(timer(finishAt = 5_000))
        dao.save(timer(finishAt = 9_000))

        val rows = dao.getAll()
        assertEquals(1, rows.size)
        assertEquals(rowId, rows.single().id)
        assertEquals(9_000L, rows.single().finishAt)
    }

    @Test
    fun timerReplaceBySourceDropsOnlyThatSourcesRows() = runBlocking {
        val dao = database.upgradeTimerDao()
        dao.save(timer(itemName = "Cannon", sourceId = "import"))
        dao.save(timer(itemName = "Archer Tower", sourceId = "import"))
        dao.save(timer(itemName = "Wall", sourceId = "manual"))

        dao.replaceBySource("import", listOf(timer(itemName = "Mortar", sourceId = "import")))

        val names = dao.getAll().map { it.itemName }.sorted()
        assertEquals(listOf("Mortar", "Wall"), names)
    }

    @Test
    fun timerFindMatchesNullVillageType() = runBlocking {
        val dao = database.upgradeTimerDao()
        dao.save(timer(villageType = null))

        val found = dao.find(null, "PET_HOUSE", "Pet House")
        assertEquals("Pet House", found?.itemName)
    }

    private fun snapshot(
        currentValue: Int = 120,
        observedAt: Long = 1_700_000_000_000
    ) = ResourceSnapshotEntity(
        id = 0,
        game = "GENSHIN",
        resourceType = "ORIGINAL_RESIN",
        currentValue = currentValue,
        maximumValue = 200,
        observedAt = observedAt,
        regenerationIntervalSeconds = 480,
        sourceId = "manual",
        syncStatus = "MANUAL"
    )

    private fun timer(
        itemName: String = "Pet House",
        finishAt: Long = 1_700_003_600_000,
        sourceId: String = "manual",
        villageType: String? = "HOME_VILLAGE"
    ) = UpgradeTimerEntity(
        id = 0,
        accountId = null,
        villageType = villageType,
        category = "PET_HOUSE",
        itemName = itemName,
        levelBefore = 3,
        levelTarget = 4,
        startedAt = null,
        finishAt = finishAt,
        importedAt = null,
        updatedAt = 1_700_000_100_000,
        sourceId = sourceId,
        confidence = "HIGH"
    )
}
