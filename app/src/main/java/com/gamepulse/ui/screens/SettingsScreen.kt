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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                    onSuccess = { "Backup tersimpan ke file yang dipilih." },
                    onFailure = { "Backup gagal: ${it.message ?: "tidak diketahui"}" }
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
                title = "Settings",
                subtitle = "Personalize your GamePulse",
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
                    "Liquid Glass intensity",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text("Pilih kekuatan efek visual aplikasi", color = subColor, fontSize = 11.sp)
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
                                option.title,
                                color = textColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(option.subtitle, color = subColor, fontSize = 11.sp)
                        }
                        if (active) {
                            Text(
                                "âœ“",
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
                Text("Appearance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Ikuti sistem atau pilih tema sendiri", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                GameSegmentedControl(
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = onThemeMode,
                    label = { it.label },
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
                Text("Backup & restore", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "Simpan data lokal ke file JSON atau pulihkan dari backup.",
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
                    ) { Text("Backup") }
                    TextButton(
                        modifier = Modifier
                            .weight(1f)
                            .minTouchTarget(),
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        enabled = !backupBusy
                    ) { Text("Restore") }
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
                    "Game accent colors",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    "Adaptive per game. Kamu bisa mengganti warna primer dan sekunder.",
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
                Text("Performance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "Lite Mode akan mengurangi ambient glow dan efek blur non-esensial. Pengaturan ini akan ditambahkan setelah profil visual stabil.",
                    color = subColor,
                    fontSize = 11.sp
                )
            }
        }
        item { Text("Preferences are saved automatically.", color = subColor, fontSize = 10.sp) }
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { if (!backupBusy) pendingRestore = null },
            title = { Text("Restore backup?") },
            text = {
                Text(
                    "Data backup digabungkan dengan data lokal. Snapshot dan timer dengan kunci sama ditimpa, dan pengaturan tampilan diganti."
                )
            },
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
                                onSuccess = { "Restore selesai: ${it.snapshots} snapshot, ${it.timers} timer." },
                                onFailure = { "Restore gagal: ${it.message ?: "tidak diketahui"}" }
                            )
                            backupBusy = false
                        }
                    }
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    enabled = !backupBusy,
                    onClick = { pendingRestore = null }
                ) { Text("Batal") }
            }
        )
    }
}
