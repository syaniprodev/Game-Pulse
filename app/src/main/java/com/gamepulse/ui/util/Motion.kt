package com.gamepulse.ui.util

import android.animation.ValueAnimator
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable

/**
 * True when the platform "Animator duration scale" is disabled (0x), which is how
 * Android exposes the reduced-motion preference. Compose animation specs are replaced
 * with [snap] when this is true; information-only updates (countdown ticks) still run.
 */
@Composable
fun rememberReducedMotion(): Boolean = !ValueAnimator.areAnimatorsEnabled()

fun <T> motionSpec(reducedMotion: Boolean, spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
    if (reducedMotion) snap() else spec
