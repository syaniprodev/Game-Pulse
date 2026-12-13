package com.gamepulse.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NightBackground = Color(0xFF080D18)
val NightSurface = Color(0xFF111A2A)
val DayBackground = Color(0xFFF1F5FC)
val DaySurface = Color(0xFFFFFFFF)

@Composable
fun gamePulseColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = Color(0xFF83B5FF),
        secondary = Color(0xFF7BDCCB),
        background = NightBackground,
        surface = NightSurface,
        onPrimary = Color(0xFF07111F),
        onBackground = Color(0xFFF3F6FF),
        onSurface = Color(0xFFF3F6FF)
    )
} else {
    lightColorScheme(
        primary = Color(0xFF2868C7),
        secondary = Color(0xFF168D80),
        background = DayBackground,
        surface = DaySurface,
        onPrimary = Color.White,
        onBackground = Color(0xFF111B2C),
        onSurface = Color(0xFF111B2C)
    )
}
