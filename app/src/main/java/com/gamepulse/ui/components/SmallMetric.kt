package com.gamepulse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

internal val countdownStyle = TextStyle(
    fontFamily = FontFamily.Monospace, fontSize = 24.sp, fontFeatureSettings = "tnum"
)

@Composable
fun SmallMetric(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    isTime: Boolean = false
) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isTime) {
            Text(value, color = color, style = countdownStyle, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        } else {
            Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(label, color = color.copy(alpha = 0.78f), fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}
