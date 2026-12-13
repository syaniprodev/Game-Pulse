package com.gamepulse.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.Instant
import kotlinx.coroutines.delay

/**
 * Re-emits the current time once per second so countdowns derive from the wall clock
 * instead of a decremented counter. This is information, not decoration, so it keeps
 * running when reduced motion is enabled.
 */
@Composable
fun rememberNowTicker(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Instant.now()
        }
    }
    return now
}
