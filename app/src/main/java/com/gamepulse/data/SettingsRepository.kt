package com.gamepulse.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(
    name = "gamepulse_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

val GAME_NAMES = listOf("Genshin", "WuWa", "Clash")

data class SavedAccent(val primary: String, val secondary: String)

data class SavedSettings(
    val glassMode: String? = null,
    val themeMode: String? = null,
    val accents: Map<String, SavedAccent> = emptyMap()
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<SavedSettings> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            SavedSettings(
                glassMode = prefs[GLASS_MODE],
                themeMode = prefs[THEME_MODE],
                accents = GAME_NAMES.mapNotNull { game ->
                    val primary = prefs[accentKey(game, "primary")] ?: return@mapNotNull null
                    val secondary = prefs[accentKey(game, "secondary")] ?: return@mapNotNull null
                    game to SavedAccent(primary, secondary)
                }.toMap()
            )
        }

    suspend fun setGlassMode(name: String) {
        dataStore.edit { it[GLASS_MODE] = name }
    }

    suspend fun setThemeMode(name: String) {
        dataStore.edit { it[THEME_MODE] = name }
    }

    suspend fun setAccent(game: String, primary: String, secondary: String) {
        dataStore.edit {
            it[accentKey(game, "primary")] = primary
            it[accentKey(game, "secondary")] = secondary
        }
    }
}

private val GLASS_MODE = stringPreferencesKey("glass_mode")
private val THEME_MODE = stringPreferencesKey("theme_mode")

private fun accentKey(game: String, slot: String) = stringPreferencesKey("accent_${game}_$slot")
