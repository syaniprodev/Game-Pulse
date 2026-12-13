package com.gamepulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode

/**
 * Translucent card with a fine luminous edge and a restrained accent glow.
 * Blur is never applied to text; the glass look comes from layered translucency.
 */
@Composable
fun GlassCard(
    mode: GlassMode,
    accent: GameAccent,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val (surfaceAlpha, edgeAlpha, glowAlpha, elevation) = when (mode) {
        GlassMode.MINIMAL -> listOf(0.94f, 0.10f, 0.04f, 3f)
        GlassMode.BALANCE -> listOf(0.78f, 0.24f, 0.13f, 8f)
        GlassMode.FULL -> listOf(0.63f, 0.42f, 0.25f, 14f)
    }
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .shadow(elevation.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = surfaceAlpha * 0.19f),
                        Color(0xFF6B8FCD).copy(alpha = surfaceAlpha * 0.08f),
                        Color.White.copy(alpha = surfaceAlpha * 0.035f)
                    )
                )
            )
            .border(
                androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = edgeAlpha + 0.12f),
                            accent.primary.copy(alpha = edgeAlpha),
                            Color.White.copy(alpha = edgeAlpha * 0.35f)
                        )
                    )
                ),
                shape
            )
            .background(accent.primary.copy(alpha = glowAlpha * 0.055f))
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content
    )
}
