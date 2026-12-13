package com.gamepulse.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.ui.AppTab
import com.gamepulse.ui.components.DemoBadge
import com.gamepulse.ui.components.GlassCard
import com.gamepulse.ui.components.ResourceCard
import com.gamepulse.ui.components.ScreenHeader
import com.gamepulse.ui.components.SmallMetric
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.accentFor
import com.gamepulse.ui.util.minTouchTarget

@Composable
fun HomeScreen(
    glassMode: GlassMode,
    accents: Map<String, GameAccent>,
    textColor: Color,
    subColor: Color,
    onNavigate: (AppTab) -> Unit
) {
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
                current = 145,
                maximum = 200,
                fullIn = "07:20:00",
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
                current = 180,
                maximum = 240,
                fullIn = "06:00:00",
                accent = accents.accentFor("WuWa"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                footer = "Waveplate Crystal Â· data belum disambungkan",
                onClick = { onNavigate(AppTab.WUWA) }
            )
        }
        item {
            GlassCard(glassMode, accents.accentFor("Clash"), Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Clash of Clans",
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text("Village upgrade overview", color = subColor, fontSize = 11.sp)
                    }
                    DemoBadge()
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallMetric("3", "Active", accents.accentFor("Clash").primary, Modifier.weight(1f))
                    SmallMetric("2", "Available", textColor, Modifier.weight(1f))
                    SmallMetric("05:32", "Next finish", textColor, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                TextButton(
                    modifier = Modifier.minTouchTarget(),
                    onClick = { onNavigate(AppTab.CLASH) }
                ) { Text("Open Clash monitor  â†’") }
            }
        }
        item {
            Text(
                "Preview data only. API sync, imports, and live timers are not connected yet.",
                color = subColor,
                fontSize = 10.sp
            )
        }
    }
}
