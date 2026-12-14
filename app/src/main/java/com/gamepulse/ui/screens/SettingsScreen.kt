package com.gamepulse.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.R
import com.gamepulse.data.GAME_NAMES
import com.gamepulse.data.backup.BackupRestoreResult
import com.gamepulse.ui.components.AccentEditor
import com.gamepulse.ui.components.GameSegmentedControl
import com.gamepulse.ui.components.GlassCard
import com.gamepulse.ui.components.NotificationSettingsCard
import com.gamepulse.ui.components.ScreenHeader
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.ThemeMode
import com.gamepulse.ui.model.accentFor
import com.gamepulse.ui.util.minTouchTarget
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    glassMode: GlassMode,
    onGlassMode: (GlassMode) -> Unit,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    accents: Map<String, GameAccent>,
    onAccentChange: (String, GameAccent) -> Unit,
    onExportBackup: suspend (Uri) -> Result<Unit>,
    onRestoreBackup: suspend (Uri) -> Result<BackupRestoreResult>,
    textColor: Color,
    subColor: Color
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    var backupBusy by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            backupBusy = true
            backupMessage = null
            scope.launch {
                backupMessage = onExportBackup(uri).fold(
                    onSuccess = { resources.getString(R.string.settings_backup_saved) },
                    onFailure = {
                        resources.getString(
                            R.string.settings_backup_failed,
                            it.message ?: resources.getString(R.string.error_unknown)
                        )
                    }
                )
                backupBusy = false
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            ScreenHeader(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle),
                textColor = textColor,
                subColor = subColor
            )
        }
        item {
            GlassCard(
                glassMode,
                GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(R.string.settings_glass_title),
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(stringResource(R.string.settings_glass_description), color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                GlassMode.entries.forEach { option ->
                    val active = option == glassMode
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (active) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .selectable(
                                selected = active,
                                role = Role.RadioButton,
                                onClick = { onGlassMode(option) }
                            )
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(option.titleRes),
                                color = textColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(stringResource(option.subtitleRes), color = subColor, fontSize = 11.sp)
                        }
                        if (active) {
                            Text(
                                stringResource(R.string.settings_glass_selected),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item {
            GlassCard(
                glassMode,
                GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_appearance), color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(stringResource(R.string.settings_appearance_description), color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                GameSegmentedControl(
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = onThemeMode,
                    label = { resources.getString(it.labelRes) },
                    accent = MaterialTheme.colorScheme.primary,
                    textColor = textColor
                )
            }
        }
        item {
            NotificationSettingsCard(glassMode, textColor, subColor)
        }
        item {
            GlassCard(
                glassMode,
                GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_backup_title), color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    stringResource(R.string.settings_backup_description),
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .minTouchTarget(),
                        onClick = { exportLauncher.launch("gamepulse-backup-${LocalDate.now()}.json") },
                        enabled = !backupBusy
                    ) { Text(stringResource(R.string.settings_backup)) }
                    TextButton(
                        modifier = Modifier
                            .weight(1f)
                            .minTouchTarget(),
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        enabled = !backupBusy
                    ) { Text(stringResource(R.string.settings_restore)) }
                }
                backupMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
            }
        }
        item {
            Column {
                Text(
                    stringResource(R.string.settings_accents),
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    stringResource(R.string.settings_accents_description),
                    color = subColor,
                    fontSize = 11.sp
                )
            }
        }
        items(GAME_NAMES) { game ->
            AccentEditor(game, accents.accentFor(game), glassMode, textColor, subColor) { value ->
                onAccentChange(game, value)
            }
        }
        item {
            GlassCard(
                glassMode,
                GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_performance), color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    stringResource(R.string.settings_performance_description),
                    color = subColor,
                    fontSize = 11.sp
                )
            }
        }
        item { Text(stringResource(R.string.settings_autosave), color = subColor, fontSize = 10.sp) }
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { if (!backupBusy) pendingRestore = null },
            title = { Text(stringResource(R.string.settings_restore_title)) },
            text = { Text(stringResource(R.string.settings_restore_description)) },
            confirmButton = {
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    enabled = !backupBusy,
                    onClick = {
                        pendingRestore = null
                        backupBusy = true
                        backupMessage = null
                        scope.launch {
                            backupMessage = onRestoreBackup(uri).fold(
                                onSuccess = {
                                    resources.getString(R.string.settings_restore_success, it.snapshots, it.timers)
                                },
                                onFailure = {
                                    resources.getString(
                                        R.string.settings_restore_failed,
                                        it.message ?: resources.getString(R.string.error_unknown)
                                    )
                                }
                            )
                            backupBusy = false
                        }
                    }
                ) { Text(stringResource(R.string.settings_restore)) }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    enabled = !backupBusy,
                    onClick = { pendingRestore = null }
                ) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
