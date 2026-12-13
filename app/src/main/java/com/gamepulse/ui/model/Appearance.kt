package com.gamepulse.ui.model

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

enum class GlassMode(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Bersih, blur/glow sangat tipis"),
    BALANCE("Balance", "Glass, gradient, dan glow seimbang"),
    FULL("Full", "Transparansi dan ambient glow lebih kuat")
}

data class GameAccent(val primary: Color, val secondary: Color)

val defaultAccents = mapOf(
    "Genshin" to GameAccent(Color(0xFFE8B65C), Color(0xFFD88C42)),
    "WuWa" to GameAccent(Color(0xFF4FD0C3), Color(0xFF568BEF)),
    "Clash" to GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E))
)
