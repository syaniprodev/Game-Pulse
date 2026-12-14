package com.gamepulse.ui.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.gamepulse.R
import com.gamepulse.data.GAME_NAMES

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_theme_system),
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark)
}

enum class GlassMode(@StringRes val titleRes: Int, @StringRes val subtitleRes: Int) {
    MINIMAL(R.string.settings_glass_minimal, R.string.settings_glass_minimal_description),
    BALANCE(R.string.settings_glass_balance, R.string.settings_glass_balance_description),
    FULL(R.string.settings_glass_full, R.string.settings_glass_full_description)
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
