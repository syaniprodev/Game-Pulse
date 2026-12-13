package com.gamepulse.ui.model

import androidx.compose.ui.graphics.Color
import com.gamepulse.data.GAME_NAMES

enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

enum class GlassMode(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Bersih, blur/glow sangat tipis"),
    BALANCE("Balance", "Glass, gradient, dan glow seimbang"),
    FULL("Full", "Transparansi dan ambient glow lebih kuat")
}

data class GameAccent(val primary: Color, val secondary: Color)

val FallbackAccent = GameAccent(Color(0xFF83B5FF), Color(0xFF7BDCCB))

private val accentPalettes = mapOf(
    "Genshin" to GameAccent(Color(0xFFE8B65C), Color(0xFFD88C42)),
    "WuWa" to GameAccent(Color(0xFF4FD0C3), Color(0xFF568BEF)),
    "Clash" to GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E))
)

/**
 * Derived from the single game list, so every known game has an accent even when a
 * palette has not been added yet.
 */
val defaultAccents: Map<String, GameAccent> =
    GAME_NAMES.associateWith { accentPalettes[it] ?: FallbackAccent }

/** Safe accent lookup: never throws for an unknown or newly added game. */
fun Map<String, GameAccent>.accentFor(game: String): GameAccent =
    this[game] ?: defaultAccents[game] ?: FallbackAccent
