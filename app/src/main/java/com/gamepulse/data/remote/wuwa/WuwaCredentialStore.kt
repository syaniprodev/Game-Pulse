package com.gamepulse.data.remote.wuwa

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamepulse.core.security.SecretCodec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.wuwaDataStore by preferencesDataStore(name = "gamepulse_wuwa")

/**
 * Stores the launcher oauthCode encrypted by [SecretCodec].
 * Player UID and region are plain preferences; only the code is a credential.
 */
class WuwaCredentialStore(context: Context, private val codec: SecretCodec) {
    private val dataStore = context.applicationContext.wuwaDataStore

    val credentials: Flow<WuwaLauncherCredentials?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val playerId = prefs[PLAYER_ID] ?: return@map null
            val region = prefs[REGION]
                ?.let { name -> WuwaRegion.entries.firstOrNull { it.name == name } }
                ?: return@map null
            val oauthCode = prefs[OAUTH_CODE]
                ?.let { encrypted -> runCatching { codec.decrypt(encrypted) }.getOrNull() }
                ?: return@map null
            runCatching {
                WuwaLauncherCredentials(oauthCode = oauthCode, playerId = playerId, region = region)
            }.getOrNull()
        }

    suspend fun save(credentials: WuwaLauncherCredentials) {
        dataStore.edit { prefs ->
            prefs[PLAYER_ID] = credentials.playerId
            prefs[REGION] = credentials.region.name
            prefs[OAUTH_CODE] = codec.encrypt(credentials.oauthCode)
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(PLAYER_ID)
            prefs.remove(REGION)
            prefs.remove(OAUTH_CODE)
        }
    }

    private companion object {
        val OAUTH_CODE = stringPreferencesKey("wuwa_oauth_code_encrypted")
        val PLAYER_ID = stringPreferencesKey("wuwa_player_id")
        val REGION = stringPreferencesKey("wuwa_region")
    }
}
