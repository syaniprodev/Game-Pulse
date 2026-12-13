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
import com.gamepulse.data.remote.wuwa.WuwaCredentialStore
import com.gamepulse.data.remote.wuwa.WuwaError
import com.gamepulse.data.remote.wuwa.WuwaLauncherCredentials
import com.gamepulse.data.remote.wuwa.WuwaLauncherResourceProvider
import com.gamepulse.data.remote.wuwa.WuwaRegion
import com.gamepulse.data.remote.wuwa.WuwaResult
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.minTouchTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WuwaSyncDependencies(
    val store: WuwaCredentialStore,
    val provider: WuwaLauncherResourceProvider
)

@Composable
fun WuwaSyncCard(
    store: WuwaCredentialStore,
    provider: WuwaLauncherResourceProvider,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val saved by store.credentials.collectAsState(initial = null)
    // The oauth code is a live secret: keep it out of saved instance state on purpose.
    var oauthText by remember { mutableStateOf("") }
    var playerIdText by rememberSaveable { mutableStateOf("") }
    var regionName by rememberSaveable { mutableStateOf(WuwaRegion.ASIA.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val region = WuwaRegion.entries.firstOrNull { it.name == regionName } ?: WuwaRegion.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Kuro launcher sync", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Endpoint tidak resmi. oauthCode disimpan terenkripsi di perangkat ini dan hanya dikirim ke server launcher Kuro.",
            color = subColor,
            fontSize = 10.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Akun tersimpan: UID ${account.playerId} - region ${account.region.label}",
                color = accent.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = oauthText,
            onValueChange = {
                oauthText = it.trim()
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("oauthCode launcher") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = playerIdText,
            onValueChange = {
                playerIdText = it.filter(Char::isDigit).take(20)
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("UID pemain") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text("Region", color = subColor, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        GameSegmentedControl(
            options = WuwaRegion.entries,
            selected = region,
            onSelect = {
                regionName = it.name
                message = null
            },
            label = { it.label },
            accent = accent.primary,
            textColor = textColor,
            fontSize = 10
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val oauth = oauthText.trim()
                    val playerId = playerIdText.trim()
                    val validation = when {
                        !WuwaLauncherCredentials.isValidOauthCode(oauth) ->
                            "oauthCode tidak valid."
                        !WuwaLauncherCredentials.isValidPlayerId(playerId) ->
                            "UID harus berupa angka."
                        else -> null
                    }
                    if (validation != null) {
                        message = validation
                    } else {
                        scope.launch {
                            runCatching { WuwaLauncherCredentials(oauth, playerId, region) }
                                .onSuccess { credentials ->
                                    store.save(credentials)
                                    oauthText = ""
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
                                is WuwaResult.Success ->
                                    "Sync berhasil: ${result.value.currentValue}/${result.value.maximumValue} Waveplate."
                                is WuwaResult.Failure -> result.error.toMessage()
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
                            message = "Kredensial Kuro dihapus."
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

private fun WuwaError.toMessage(): String = when (this) {
    is WuwaError.InvalidToken ->
        "Token launcher tidak valid (kode $code). Ambil oauthCode baru dari launcher PC."
    is WuwaError.ServerRejected ->
        "Server Kuro menolak permintaan (kode $code): $message"
    is WuwaError.Retrying ->
        "Server Kuro sedang menyiapkan data (kode $code). Coba lagi."
    WuwaError.RateLimited ->
        "Permintaan dibatasi (HTTP 429). Tunggu lalu coba lagi."
    is WuwaError.MalformedResponse ->
        "Respons Kuro tidak dikenali: $detail"
    is WuwaError.Transport ->
        "Koneksi gagal: $detail"
    is WuwaError.Storage ->
        "Penyimpanan gagal: $detail"
}
