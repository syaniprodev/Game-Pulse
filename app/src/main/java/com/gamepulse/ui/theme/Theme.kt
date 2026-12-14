package com.gamepulse.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Graphite instrument ramp, tinted cool like a night-shift panel.
val NightBackground = Color(0xFF0B0E13)
val NightSurface = Color(0xFF12161C)
val NightSurfaceRaised = Color(0xFF1A1F27)
val DayBackground = Color(0xFFF4F5F7)
val DaySurface = Color(0xFFFFFFFF)

// One lamp color for the live/local indicator. Never used as a surface.
val LiveAmber = Color(0xFFE9A94E)

@Composable
fun gamePulseColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = Color(0xFFE9ECF2),
        onPrimary = Color(0xFF10131A),
        secondary = Color(0xFF9AA3B2),
        background = NightBackground,
        onBackground = Color(0xFFE9ECF2),
        surface = NightSurface,
        onSurface = Color(0xFFE9ECF2),
        surfaceVariant = NightSurfaceRaised,
        onSurfaceVariant = Color(0xFF9AA3B2),
        outline = Color(0xFF2A303A),
        error = Color(0xFFE07A6A)
    )
} else {
    lightColorScheme(
        primary = Color(0xFF1B1F27),
        onPrimary = Color(0xFFF7F8FA),
        secondary = Color(0xFF5A6270),
        background = DayBackground,
        onBackground = Color(0xFF14171D),
        surface = DaySurface,
        onSurface = Color(0xFF14171D),
        surfaceVariant = Color(0xFFEDEFF2),
        onSurfaceVariant = Color(0xFF5A6270),
        outline = Color(0xFFDDE1E6),
        error = Color(0xFFB4433A)
    )
}

// One sans family for the interface, monospace for readouts and figures.
object GamePulseType {
    val title = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium)
    val headline = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium)
    val body = TextStyle(fontSize = 13.sp)
    val caption = TextStyle(fontSize = 12.sp)
    val label = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
    val micro = TextStyle(fontSize = 10.sp)
    val readoutLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 24.sp,
        fontFeatureSettings = "tnum"
    )
    val readout = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        fontFeatureSettings = "tnum"
    )
    val meta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        fontFeatureSettings = "tnum"
    )
}
