package com.gamepulse.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.core.time.formatDuration
import com.gamepulse.core.validation.ManualEntryResult
import com.gamepulse.core.validation.ManualEntryValidator
import com.gamepulse.data.ocr.OcrEngine
import com.gamepulse.domain.model.ProviderAvailability
import com.gamepulse.domain.model.ProviderStatus
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.regeneration.RegenerationCalculator
import com.gamepulse.domain.sync.SourceFreshness
import com.gamepulse.ui.components.GlassCard
import com.gamepulse.ui.components.HoYoLabSyncCard
import com.gamepulse.ui.components.HoYoLabSyncDependencies
import com.gamepulse.ui.components.ResourceRing
import com.gamepulse.ui.components.ScreenHeader
import com.gamepulse.ui.components.ScreenshotImportCard
import com.gamepulse.ui.components.StatusBadge
import com.gamepulse.ui.components.WuwaSyncCard
import com.gamepulse.ui.components.WuwaSyncDependencies
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.formatTimestamp
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.rememberNowTicker
import com.gamepulse.ui.util.toLabel
import com.gamepulse.ui.util.toMessage
import kotlinx.coroutines.launch

@Composable
fun ResourceDetailScreen(
    config: ResourceConfig,
    snapshot: ResourceSnapshot?,
    title: String,
    subtitle: String,
    rate: String,
    providers: List<ProviderStatus>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    extra: String = "",
    hoYoLab: HoYoLabSyncDependencies? = null,
    wuwa: WuwaSyncDependencies? = null,
    ocrEngine: OcrEngine? = null,
    onSaveScreenshotValue: suspend (Int) -> Result<Unit>,
    onSaveValue: suspend (Int) -> Result<Unit>
) {
    val now = rememberNowTicker()
    val calculator = remember { RegenerationCalculator() }
    val state = snapshot?.let { calculator.stateAt(it, now) }
    val effectiveStatus = snapshot?.let { SourceFreshness.effectiveStatus(it, now) }
    val scope = rememberCoroutineScope()
    var valueText by rememberSaveable(config.game.name, config.resourceType.name) { mutableStateOf("") }
    var inputError by remember { mutableStateOf<com.gamepulse.core.validation.ManualEntryError?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    val errorText = inputError?.toMessage()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            ScreenHeader(
                title = title,
                subtitle = "Resource monitor",
                textColor = textColor,
                subColor = subColor
            )
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (snapshot == null) {
                        StatusBadge("BELUM ADA DATA", subColor)
                    } else {
                        StatusBadge(effectiveStatus?.name ?: snapshot.syncStatus.name, accent.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                ResourceRing(
                    progress = state?.progress ?: 0f,
                    value = state?.currentValue?.toString() ?: "–",
                    suffix = "/ ${config.maximum}",
                    accent = accent,
                    textColor = textColor,
                    size = 150.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
                Text(subtitle, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(rate, color = subColor, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Text(
                    state?.let { formatDuration(it.secondsToFull) } ?: "--:--:--",
                    color = accent.primary,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light
                )
                Text("Estimated time until full", color = subColor, fontSize = 11.sp)
                if (snapshot != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sumber: ${snapshot.sourceId} · diamati ${formatTimestamp(snapshot.observedAt)} · umur data ${formatDuration(SourceFreshness.age(snapshot, now).seconds)}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Text(
                        "Nilai dihitung dari timestamp absolut, bukan counter yang dikurangi.",
                        color = subColor,
                        fontSize = 10.sp
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Belum ada data tersimpan. Masukkan nilai manual di bawah.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
                if (extra.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(extra, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Status provider",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                providers.forEach { provider ->
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            provider.displayName,
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(
                            provider.availability.toLabel(),
                            if (provider.availability == ProviderAvailability.AVAILABLE) {
                                accent.primary
                            } else {
                                subColor
                            }
                        )
                    }
                    Text(
                        "${provider.classification.toLabel()} · ${provider.detail}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
        hoYoLab?.let { dependencies ->
            item {
                HoYoLabSyncCard(
                    store = dependencies.store,
                    provider = dependencies.provider,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor
                )
            }
        }
        wuwa?.let { dependencies ->
            item {
                WuwaSyncCard(
                    store = dependencies.store,
                    provider = dependencies.provider,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor
                )
            }
        }
        ocrEngine?.let { engine ->
            item {
                ScreenshotImportCard(
                    config = config,
                    ocrEngine = engine,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor,
                    onSaveValue = onSaveScreenshotValue
                )
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual input", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Data disimpan lokal dan bertahan setelah aplikasi ditutup.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it.filter(Char::isDigit).take(4)
                        inputError = null
                        saveMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Current $subtitle (0–${config.maximum})") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText == null) {
                        null
                    } else {
                        { Text(errorText) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tersimpan otomatis setelah ditekan Simpan.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        modifier = Modifier.minTouchTarget(),
                        onClick = {
                            when (val parsed = ManualEntryValidator.resourceValue(valueText, config.maximum)) {
                                is ManualEntryResult.Invalid -> inputError = parsed.error
                                is ManualEntryResult.Valid -> scope.launch {
                                    val result = onSaveValue(parsed.value)
                                    saveMessage = result.fold(
                                        onSuccess = { "Nilai tersimpan." },
                                        onFailure = { it.message ?: "Gagal menyimpan nilai." }
                                    )
                                    if (result.isSuccess) valueText = ""
                                }
                            }
                        },
                        enabled = valueText.isNotBlank()
                    ) { Text("Simpan") }
                }
                saveMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text(
                    "Notification thresholds",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text("80% · 90% · 100%", color = subColor, fontSize = 12.sp)
                Text(
                    "Pengingat dijadwalkan dari data tersimpan. Atur izin notifikasi dan alarm presisi di Settings.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}
