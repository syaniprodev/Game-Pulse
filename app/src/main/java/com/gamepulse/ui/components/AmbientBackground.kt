package com.gamepulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gamepulse.ui.model.GlassMode

/**
 * Static ambient orbs. Blur is applied only to these background shapes, never to text,
 * and nothing here animates, so reduced-motion needs no special handling.
 */
@Composable
fun AmbientBackground(darkTheme: Boolean, mode: GlassMode) {
    if (mode == GlassMode.MINIMAL) return
    val alpha = when (mode) {
        GlassMode.MINIMAL -> 0f
        GlassMode.BALANCE -> if (darkTheme) 0.16f else 0.28f
        GlassMode.FULL -> if (darkTheme) 0.27f else 0.38f
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.TopStart)
                .offset(x = (-115).dp, y = (-90).dp)
                .blur(if (mode == GlassMode.FULL) 74.dp else 56.dp)
                .background(Color(0xFF347DFF).copy(alpha = alpha), CircleShape)
        )
        Box(
            Modifier
                .size(320.dp)
                .align(Alignment.TopEnd)
                .offset(x = 120.dp, y = 140.dp)
                .blur(if (mode == GlassMode.FULL) 84.dp else 62.dp)
                .background(Color(0xFFB36BFF).copy(alpha = alpha * 0.82f), CircleShape)
        )
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter)
                .offset(x = 0.dp, y = 160.dp)
                .blur(if (mode == GlassMode.FULL) 88.dp else 64.dp)
                .background(Color(0xFF36CFA7).copy(alpha = alpha * 0.78f), CircleShape)
        )
    }
}
