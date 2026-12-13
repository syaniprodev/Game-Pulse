package com.gamepulse.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.gamepulse.core.time.Clock
import com.gamepulse.core.validation.ManualEntryResult
import com.gamepulse.core.validation.ManualEntryValidator
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.timer.UpgradeTimerEngine
import com.gamepulse.ui.components.CocImportCard
import com.gamepulse.ui.components.GameSegmentedControl
import com.gamepulse.ui.components.GlassCard
import com.gamepulse.ui.components.ScreenHeader
import com.gamepulse.ui.components.StatusBadge
import com.gamepulse.ui.components.TimerCorrectionDialog
import com.gamepulse.ui.components.UpgradeTimerCard
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.rememberNowTicker
import com.gamepulse.ui.util.toLabel
import com.gamepulse.ui.util.toMessage
import com.gamepulse.ui.util.toVillageLabel
import java.time.Instant
import kotlinx.coroutines.launch

@Composable
fun ClashScreen(
    village: VillageType,
    onVillageChange: (VillageType) -> Unit,
    timers: List<UpgradeTimer>,
    onSaveTimer: suspend (UpgradeTimer) -> Result<Long>,
    onDeleteTimer: suspend (Long) -> Result<Unit>,
    onReplaceImported: suspend (List<UpgradeTimer>) -> Result<Unit>,
    onCorrectTimer: suspend (Long, Instant, Instant) -> Result<Unit>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val now = rememberNowTicker()
    val engine = UpgradeTimerEngine(Clock { now })
    val categories = remember(village) {
        if (village == VillageType.HOME_VILLAGE) {
            listOf(UpgradeCategory.BUILDER, UpgradeCategory.LABORATORY, UpgradeCategory.PET_HOUSE)
        } else {
            listOf(UpgradeCategory.MASTER_BUILDER, UpgradeCategory.STAR_LABORATORY)
        }
    }
    var selectedCategory by rememberSaveable(village.name) { mutableStateOf(categories.first().name) }
    var itemName by rememberSaveable(village.name) { mutableStateOf("") }
    var minutesText by rememberSaveable(village.name) { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var formMessage by remember { mutableStateOf<String?>(null) }
    var correctingTimer by remember { mutableStateOf<UpgradeTimer?>(null) }
    val scope = rememberCoroutineScope()
    val villageTimers = timers.filter { it.villageType == village }.sortedBy { it.finishAt }

    correctingTimer?.let { timer ->
        TimerCorrectionDialog(
            timer = timer,
            onDismiss = { correctingTimer = null },
            onSave = { minutes ->
                val current = Instant.now()
                onCorrectTimer(timer.id, current.plusSeconds(minutes * 60L), current)
            }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            ScreenHeader(
                title = "Clash of Clans",
                subtitle = "Upgrade progress monitor",
                textColor = textColor,
                subColor = subColor
            )
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                GameSegmentedControl(
                    options = VillageType.entries,
                    selected = village,
                    onSelect = onVillageChange,
                    label = { it.toVillageLabel() },
                    accent = accent.primary,
                    textColor = textColor
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${village.toVillageLabel()} · active upgrades",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge("${villageTimers.size} TIMER", accent.primary)
            }
        }
        if (villageTimers.isEmpty()) {
            item {
                GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                    Text(
                        "Belum ada timer tersimpan.",
                        color = textColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        "Tambahkan upgrade manual di bawah. Timer dihitung dari finishAt absolut.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        items(villageTimers, key = { it.id }) { timer ->
            UpgradeTimerCard(
                timer = timer,
                state = engine.stateAt(timer, now),
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onCorrect = { correctingTimer = timer },
                onDelete = {
                    scope.launch {
                        val result = onDeleteTimer(timer.id)
                        if (result.isFailure) {
                            formError = result.exceptionOrNull()?.message ?: "Gagal menghapus timer."
                        }
                    }
                }
            )
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual timer", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Catat upgrade yang sedang berjalan. Data disimpan lokal.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Item / upgrade name") },
                    singleLine = true,
                    isError = formError != null && itemName.isBlank()
                )
                Spacer(Modifier.height(8.dp))
                GameSegmentedControl(
                    options = categories,
                    selected = categories.firstOrNull { it.name == selectedCategory },
                    onSelect = { selectedCategory = it.name },
                    label = { it.toLabel() },
                    accent = accent.primary,
                    textColor = textColor,
                    fontSize = 10
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Finish in (minutes, 1–${ManualEntryValidator.MAX_TIMER_MINUTES})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                formError?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
                formMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mulai dihitung dari sekarang.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        modifier = Modifier.minTouchTarget(),
                        onClick = {
                            val name = ManualEntryValidator.itemName(itemName)
                            val minutes = ManualEntryValidator.timerMinutes(minutesText)
                            formError = when {
                                name is ManualEntryResult.Invalid -> name.error.toMessage()
                                minutes is ManualEntryResult.Invalid -> minutes.error.toMessage()
                                else -> null
                            }
                            if (name is ManualEntryResult.Valid && minutes is ManualEntryResult.Valid) {
                                val enteredAt = Instant.now()
                                val category = categories.firstOrNull { it.name == selectedCategory }
                                    ?: categories.first()
                                val timer = UpgradeTimer(
                                    villageType = village,
                                    category = category,
                                    itemName = name.value,
                                    startedAt = enteredAt,
                                    finishAt = enteredAt.plusSeconds(minutes.value * 60L),
                                    updatedAt = enteredAt,
                                    sourceId = "manual",
                                    confidence = TimerConfidence.HIGH
                                )
                                scope.launch {
                                    val result = onSaveTimer(timer)
                                    result.fold(
                                        onSuccess = {
                                            itemName = ""
                                            minutesText = ""
                                            formMessage = "Timer tersimpan."
                                        },
                                        onFailure = {
                                            formError = it.message ?: "Gagal menyimpan timer."
                                        }
                                    )
                                }
                            }
                        },
                        enabled = itemName.isNotBlank() && minutesText.isNotBlank()
                    ) { Text("Tambah") }
                }
            }
        }
        item {
            CocImportCard(
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onApply = onReplaceImported
            )
        }
    }
}
