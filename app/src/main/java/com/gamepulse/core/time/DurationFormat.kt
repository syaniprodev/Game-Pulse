package com.gamepulse.core.time

import java.util.Locale

fun formatDuration(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val days = seconds / 86_400
    val hours = (seconds % 86_400) / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainingSeconds = seconds % 60
    val clock = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, remainingSeconds)
    return if (days > 0) "${days}d $clock" else clock
}
