package com.gamepulse.data.remote.hoyolab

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

private val Context.hoYoLabDataStore by preferencesDataStore(name = "gamepulse_hoyolab")

/**
 * Stores the HoYoLAB session cookie encrypted by [SecretCodec].
 * UID and server are plain preferences; only the cookie is a credential.
 */
class HoYoLabCredentialStore(context: Context, private val codec: SecretCodec) {
    private val dataStore = context.applicationContext.hoYoLabDataStore

    val credentials: Flow<HoYoLabCredentials?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val uid = prefs[UID] ?: return@map null
            val server = prefs[SERVER]
                ?.let { name -> HoYoLabServer.entries.firstOrNull { it.name == name } }
                ?: return@map null
            val cookie = prefs[COOKIE]
                ?.let { encrypted -> runCatching { codec.decrypt(encrypted) }.getOrNull() }
                ?: return@map null
            runCatching {
                HoYoLabCredentials(cookie = cookie, uid = uid, server = server)
            }.getOrNull()
        }

    suspend fun save(credentials: HoYoLabCredentials) {
        dataStore.edit { prefs ->
            prefs[UID] = credentials.uid
            prefs[SERVER] = credentials.server.name
            prefs[COOKIE] = codec.encrypt(credentials.cookie)
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(UID)
            prefs.remove(SERVER)
            prefs.remove(COOKIE)
        }
    }

    private companion object {
        val UID = stringPreferencesKey("hoyolab_uid")
        val SERVER = stringPreferencesKey("hoyolab_server")
        val COOKIE = stringPreferencesKey("hoyolab_cookie_encrypted")
    }
}
