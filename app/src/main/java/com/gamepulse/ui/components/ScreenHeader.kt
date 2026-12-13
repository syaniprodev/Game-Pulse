package com.gamepulse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun ScreenHeader(title: String, subtitle: String, textColor: Color, subColor: Color) {
    Column {
        Text(title, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = subColor, fontSize = 12.sp)
    }
}
