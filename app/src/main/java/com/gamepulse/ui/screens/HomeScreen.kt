package com.gamepulse.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.core.time.formatDuration
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.sync.SourceFreshness
import com.gamepulse.ui.AppTab
import com.gamepulse.ui.components.GlassCard
import com.gamepulse.ui.components.ResourceCard
import com.gamepulse.ui.components.ScreenHeader
import com.gamepulse.ui.components.SmallMetric
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.accentFor
import com.gamepulse.ui.model.homeOverview
import com.gamepulse.ui.util.formatTimestamp
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.rememberNowTicker
import com.gamepulse.ui.util.toVillageLabel
import java.time.Instant

@Composable
fun HomeScreen(
    snapshots: List<ResourceSnapshot>,
    timers: List<UpgradeTimer>,
    glassMode: GlassMode,
    accents: Map<String, GameAccent>,
    textColor: Color,
    subColor: Color,
    now: Instant = rememberNowTicker(),
    onNavigate: (AppTab) -> Unit
) {
    val overview = homeOverview(snapshots, timers, now)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            ScreenHeader(
                title = "Overview",
                subtitle = "Ringkasan resource dan progres game",
                textColor = textColor,
                subColor = subColor
            )
        }
        item {
            ResourceCard(
                title = "Genshin Impact",
                subtitle = "Original Resin",
                resource = overview.resin,
                accent = accents.accentFor("Genshin"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onClick = { onNavigate(AppTab.GENSHIN) }
            )
        }
        item {
            ResourceCard(
                title = "Wuthering Waves",
                subtitle = "Waveplate",
                resource = overview.waveplate,
                accent = accents.accentFor("WuWa"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                footer = overview.crystal?.let {
                    "Waveplate Crystal: ${it.currentValue} / ${it.maximumValue} · ${SourceFreshness.effectiveStatus(it, now)}\n" +
                        "Sumber: ${it.sourceId} · diamati ${formatTimestamp(it.observedAt)}"
                },
                onClick = { onNavigate(AppTab.WUWA) }
            )
        }
        item {
            GlassCard(glassMode, accents.accentFor("Clash"), Modifier.fillMaxWidth()) {
                Text("Clash of Clans", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                val next = overview.nextFinish
                if (next == null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Belum ada timer aktif. Impor desa atau tambah timer di monitor Clash.",
                        color = subColor, fontSize = 12.sp
                    )
                } else {
                    Text("Timer aktif", color = subColor, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallMetric(overview.homeActive.toString(), "Home Village", textColor, Modifier.weight(1f))
                        SmallMetric(overview.baseActive.toString(), "Builder Base", textColor, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    SmallMetric(
                        formatDuration(next.remaining.seconds), "Selesai berikutnya", textColor,
                        Modifier.fillMaxWidth(), isTime = true
                    )
                    val timer = next.timer
                    Text("${timer.itemName} · ${timer.villageType?.toVillageLabel()}", color = textColor, fontSize = 13.sp)
                    Text("Selesai ${formatTimestamp(timer.finishAt)}", color = subColor, fontSize = 11.sp)
                    Text(
                        "Sumber: ${timer.sourceId} · diperbarui ${formatTimestamp(timer.updatedAt)}",
                        color = subColor, fontSize = 11.sp
                    )
                    timer.importedAt?.let {
                        Text(
                            "Diimpor ${formatTimestamp(it)} · Impor ulang setelah perubahan di game.",
                            color = subColor, fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    onClick = { onNavigate(AppTab.CLASH) }
                ) {
                    Text("Buka monitor Clash", color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
