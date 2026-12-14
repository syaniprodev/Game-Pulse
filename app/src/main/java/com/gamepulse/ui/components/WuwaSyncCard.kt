package com.gamepulse.ui.components

import android.content.res.Resources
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.R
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
    val resources = LocalResources.current
    val region = WuwaRegion.entries.firstOrNull { it.name == regionName } ?: WuwaRegion.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.wuwa_title), color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            stringResource(R.string.wuwa_description),
            color = subColor,
            fontSize = 10.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.wuwa_account, account.playerId, account.region.label),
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
            label = { Text(stringResource(R.string.wuwa_oauth)) },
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
            label = { Text(stringResource(R.string.wuwa_uid)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.wuwa_region), color = subColor, fontSize = 10.sp)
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
                            resources.getString(R.string.wuwa_invalid_oauth)
                        !WuwaLauncherCredentials.isValidPlayerId(playerId) ->
                            resources.getString(R.string.wuwa_invalid_uid)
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
                                    message = resources.getString(R.string.sync_credentials_saved)
                                }
                                .onFailure { message = it.message ?: resources.getString(R.string.sync_credentials_invalid) }
                        }
                    }
                },
                enabled = !busy
            ) { Text(stringResource(R.string.action_save)) }
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val credentials = saved
                    if (credentials == null) {
                        message = resources.getString(R.string.sync_credentials_required)
                    } else {
                        scope.launch {
                            busy = true
                            val result = withContext(Dispatchers.IO) { provider.sync(credentials) }
                            busy = false
                            message = when (result) {
                                is WuwaResult.Success -> resources.getString(
                                    R.string.wuwa_synced, result.value.currentValue, result.value.maximumValue
                                )
                                is WuwaResult.Failure -> result.error.toMessage(resources)
                            }
                        }
                    }
                },
                enabled = !busy
            ) { Text(stringResource(if (busy) R.string.sync_busy else R.string.sync_action)) }
            if (saved != null) {
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    onClick = {
                        scope.launch {
                            store.clear()
                            message = resources.getString(R.string.wuwa_deleted)
                        }
                    }
                ) { Text(stringResource(R.string.action_delete)) }
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun WuwaError.toMessage(resources: Resources): String = when (this) {
    is WuwaError.InvalidToken -> resources.getString(R.string.wuwa_invalid_token, code)
    is WuwaError.ServerRejected -> resources.getString(R.string.wuwa_rejected, code, message)
    is WuwaError.Retrying -> resources.getString(R.string.wuwa_retrying, code)
    WuwaError.RateLimited -> resources.getString(R.string.wuwa_rate_limited)
    is WuwaError.MalformedResponse -> resources.getString(R.string.wuwa_malformed, detail)
    is WuwaError.Transport -> resources.getString(R.string.sync_connection_failed, detail)
    is WuwaError.Storage -> resources.getString(R.string.sync_storage_failed, detail)
}
