package com.gamepulse.ui.util

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Material minimum touch target (48 dp) for compact text buttons and chips. */
fun Modifier.minTouchTarget(): Modifier = heightIn(min = 48.dp)
