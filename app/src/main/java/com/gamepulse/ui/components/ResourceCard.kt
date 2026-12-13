package com.gamepulse.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode

@Composable
fun ResourceCard(
    title: String,
    subtitle: String,
    current: Int,
    maximum: Int,
    fullIn: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    footer: String = "",
    onClick: () -> Unit
) {
    GlassCard(
        glassMode,
        accent,
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Buka $title") { onClick() }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = subColor, fontSize = 11.sp)
            }
            DemoBadge()
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ResourceRing(current.toFloat() / maximum, current.toString(), "/ $maximum", accent, textColor)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    fullIn,
                    color = textColor,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1).sp
                )
                Text("estimated until full", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    "${maximum - current} remaining",
                    color = accent.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (footer.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(footer, color = subColor, fontSize = 10.sp)
        }
    }
}
