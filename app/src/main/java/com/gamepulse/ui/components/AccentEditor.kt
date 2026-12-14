package com.gamepulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.R
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.accentFor
import com.gamepulse.ui.model.defaultAccents
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toComposeColor
import com.gamepulse.ui.util.toHex

@Composable
fun AccentEditor(
    game: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: (GameAccent) -> Unit
) {
    var primaryHex by rememberSaveable(game) { mutableStateOf(accent.primary.toHex()) }
    var secondaryHex by rememberSaveable(game) { mutableStateOf(accent.secondary.toHex()) }
    val primaryColor = primaryHex.toComposeColor()
    val secondaryColor = secondaryHex.toComposeColor()
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(game, color = textColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(accent.primary)
            )
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(accent.secondary)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = primaryHex,
            onValueChange = { primaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.accent_primary)) },
            singleLine = true,
            isError = primaryColor == null,
            supportingText = if (primaryColor == null) {
                { Text(stringResource(R.string.accent_format)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii
            )
        )
        OutlinedTextField(
            value = secondaryHex,
            onValueChange = { secondaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.accent_secondary)) },
            singleLine = true,
            isError = secondaryColor == null,
            supportingText = if (secondaryColor == null) {
                { Text(stringResource(R.string.accent_format)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.accent_example),
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    val defaults = defaultAccents.accentFor(game)
                    primaryHex = defaults.primary.toHex()
                    secondaryHex = defaults.secondary.toHex()
                    onApply(defaults)
                }
            ) { Text(stringResource(R.string.accent_reset)) }
            Button(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    if (primaryColor != null && secondaryColor != null) {
                        onApply(GameAccent(primaryColor, secondaryColor))
                    }
                },
                enabled = primaryColor != null && secondaryColor != null
            ) { Text(stringResource(R.string.accent_apply)) }
        }
    }
}
