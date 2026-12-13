package com.gamepulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Single-choice pill row used for village, category, server and theme selection.
 * Each option is a 48 dp-tall radio button inside a selectable group, so TalkBack
 * announces the role and selected state.
 */
@Composable
fun <T> GameSegmentedControl(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    accent: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    fontSize: Int = 11
) {
    Row(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f)
                    )
                    .border(
                        1.dp,
                        if (active) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                        CircleShape
                    )
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(option),
                    color = textColor,
                    fontSize = fontSize.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
