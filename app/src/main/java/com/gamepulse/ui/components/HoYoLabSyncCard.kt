package com.gamepulse.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentialStore
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentials
import com.gamepulse.data.remote.hoyolab.HoYoLabResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabResult
import com.gamepulse.data.remote.hoyolab.HoYoLabServer
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HoYoLabSyncDependencies(
    val store: HoYoLabCredentialStore,
    val provider: HoYoLabResourceProvider
)

@Composable
fun HoYoLabSyncCard(
    store: HoYoLabCredentialStore,
    provider: HoYoLabResourceProvider,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val saved by store.credentials.collectAsState(initial = null)
    // The cookie is a live secret: keep it out of saved instance state on purpose.
    var cookieText by remember { mutableStateOf("") }
    var uidText by rememberSaveable { mutableStateOf("") }
    var serverName by rememberSaveable { mutableStateOf(HoYoLabServer.ASIA.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val server = HoYoLabServer.entries.firstOrNull { it.name == serverName } ?: HoYoLabServer.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("HoYoLAB sync", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Endpoint tidak resmi. Cookie sesi disimpan terenkripsi di perangkat ini dan hanya dikirim ke HoYoLAB.",
            color = subColor,
            fontSize = 11.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Akun tersimpan: UID ${account.uid} · server ${account.server.label}",
                color = accent.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = cookieText,
            onValueChange = {
                cookieText = it
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Cookie HoYoLAB (ltuid_v2; ltoken_v2)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = uidText,
            onValueChange = {
                uidText = it.filter(Char::isDigit).take(10)
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("UID Genshin") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text("Server", color = subColor, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        GameSegmentedControl(
            options = HoYoLabServer.entries,
            selected = server,
            onSelect = {
                serverName = it.name
                message = null
            },
            label = { it.label },
            accent = accent.primary,
            textColor = textColor
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val cookie = cookieText.trim()
                    val uid = uidText.trim()
                    val validation = when {
                        !HoYoLabCredentials.isValidCookie(cookie) ->
                            "Cookie harus berisi ltuid dan ltoken."
                        !HoYoLabCredentials.UID_PATTERN.matches(uid) ->
                            "UID harus 8-10 digit."
                        else -> null
                    }
                    if (validation != null) {
                        message = validation
                    } else {
                        scope.launch {
                            runCatching { HoYoLabCredentials(cookie, uid, server) }
                                .onSuccess { credentials ->
                                    store.save(credentials)
                                    cookieText = ""
                                    message = "Kredensial tersimpan terenkripsi."
                                }
                                .onFailure { message = it.message ?: "Kredensial tidak valid." }
                        }
                    }
                },
                enabled = !busy
            ) { Text("Simpan") }
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val credentials = saved
                    if (credentials == null) {
                        message = "Simpan kredensial terlebih dahulu."
                    } else {
                        scope.launch {
                            busy = true
                            val result = withContext(Dispatchers.IO) { provider.sync(credentials) }
                            busy = false
                            message = when (result) {
                                is HoYoLabResult.Success ->
                                    "Sync berhasil: ${result.value.currentValue}/${result.value.maximumValue} Resin."
                                is HoYoLabResult.Failure -> result.error.toMessage()
                            }
                        }
                    }
                },
                enabled = !busy
            ) { Text(if (busy) "Sync..." else "Sync") }
            if (saved != null) {
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    onClick = {
                        scope.launch {
                            store.clear()
                            message = "Kredensial HoYoLAB dihapus."
                        }
                    }
                ) { Text("Hapus") }
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}
