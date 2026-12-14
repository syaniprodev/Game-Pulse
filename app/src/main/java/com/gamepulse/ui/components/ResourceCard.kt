package com.gamepulse.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.core.time.formatDuration
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.HomeResource
import com.gamepulse.ui.util.formatTimestamp
import com.gamepulse.ui.util.minTouchTarget

@Composable
internal fun ResourceCard(
    title: String,
    subtitle: String,
    resource: HomeResource?,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    footer: String? = null,
    onClick: () -> Unit
) {
    GlassCard(
        glassMode,
        accent,
        Modifier
            .fillMaxWidth()
            .minTouchTarget()
            .clickable(role = Role.Button, onClickLabel = "Buka $title") { onClick() }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = subColor, fontSize = 11.sp)
            }
            if (resource != null) StatusBadge(resource.status.name, textColor)
        }
        Spacer(Modifier.height(14.dp))
        if (resource == null) {
            Text("Belum ada data. Ketuk untuk mengisi $subtitle.", color = textColor, fontSize = 13.sp)
        } else {
            val value = resource.value
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                ResourceRing(
                    value.progress, value.currentValue.toString(), "/ ${value.maximumValue}", accent, textColor
                )
                Column {
                    Text(formatDuration(value.secondsToFull), color = textColor, style = countdownStyle)
                    Text(
                        if (value.isFull) "Sudah penuh" else "Penuh dalam sekitar",
                        color = subColor, fontSize = 11.sp
                    )
                    if (!value.isFull) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            "${value.maximumValue - value.currentValue} lagi", color = textColor,
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Sumber: ${resource.snapshot.sourceId} · diamati ${formatTimestamp(resource.snapshot.observedAt)}",
                color = subColor, fontSize = 11.sp
            )
        }
        if (footer != null) {
            Spacer(Modifier.height(10.dp))
            Text(footer, color = subColor, fontSize = 11.sp)
        }
    }
}
