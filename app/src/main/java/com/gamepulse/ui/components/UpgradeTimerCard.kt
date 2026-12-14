package com.gamepulse.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.R
import com.gamepulse.core.time.formatDuration
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.timer.UpgradeTimerState
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.formatTimestamp
import com.gamepulse.ui.util.labelRes
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.motionSpec
import com.gamepulse.ui.util.rememberReducedMotion

@Composable
fun UpgradeTimerCard(
    timer: UpgradeTimer,
    state: UpgradeTimerState,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onCorrect: () -> Unit,
    onDelete: () -> Unit
) {
    val remaining = when (state) {
        is UpgradeTimerState.Active -> formatDuration(state.remaining.seconds)
        is UpgradeTimerState.Completed -> stringResource(R.string.clash_completed)
        is UpgradeTimerState.Invalid -> stringResource(R.string.clash_invalid)
    }
    val progress = when (state) {
        is UpgradeTimerState.Active -> state.progress ?: 0f
        is UpgradeTimerState.Completed -> 1f
        is UpgradeTimerState.Invalid -> 0f
    }
    val reducedMotion = rememberReducedMotion()
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(timer.category.labelRes()),
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(timer.itemName, color = subColor, fontSize = 11.sp)
            }
            Text(remaining, color = accent.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = motionSpec(reducedMotion, spring()),
            label = "upgrade-progress-${timer.id}"
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(textColor.copy(alpha = 0.09f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(accent.primary, accent.secondary)))
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.clash_finish_source, formatTimestamp(timer.finishAt), timer.sourceId),
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCorrect, modifier = Modifier.minTouchTarget()) { Text(stringResource(R.string.clash_correct)) }
            TextButton(onClick = onDelete, modifier = Modifier.minTouchTarget()) { Text(stringResource(R.string.action_delete)) }
        }
    }
}
