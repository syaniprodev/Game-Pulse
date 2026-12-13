package com.gamepulse.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsDataStoreIntegrationTest {
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() = runBlocking {
        repository = SettingsRepository(ApplicationProvider.getApplicationContext<Context>())
        repository.restore(SavedSettings())
    }

    @After
    fun tearDown() = runBlocking {
        repository.restore(SavedSettings())
    }

    @Test
    fun writesPersistThroughTheProductionDataStore() = runBlocking {
        repository.setGlassMode("FULL")
        repository.setThemeMode("DARK")
        repository.setAccent("Genshin", "#E8B65C", "#D88C42")

        val saved = repository.settings.first()
        assertEquals("FULL", saved.glassMode)
        assertEquals("DARK", saved.themeMode)
        assertEquals(mapOf("Genshin" to SavedAccent("#E8B65C", "#D88C42")), saved.accents)
    }

    @Test
    fun restoreReplacesAccentsAndClearsMissingValues() = runBlocking {
        repository.setGlassMode("FULL")
        repository.setAccent("Genshin", "#E8B65C", "#D88C42")
        repository.setAccent("WuWa", "#22D3EE", "#2563EB")

        repository.restore(SavedSettings(accents = mapOf("Clash" to SavedAccent("#4ADE80", "#FACC15"))))

        val saved = repository.settings.first()
        assertNull(saved.glassMode)
        assertNull(saved.themeMode)
        assertEquals(setOf("Clash"), saved.accents.keys)
        assertEquals(SavedAccent("#4ADE80", "#FACC15"), saved.accents["Clash"])
    }
}
