package com.emm.mybest.ui.components.wristband

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween

internal class FallingTab(val index: Int) {

    private val seconds = Animatable(0f)

    val secondsFalling: Float get() = seconds.value

    suspend fun fall() {
        seconds.animateTo(FALL_SECONDS, tween((FALL_SECONDS * MILLIS_PER_SECOND).toInt(), easing = LinearEasing))
    }
}

private const val FALL_SECONDS = 0.9f
private const val MILLIS_PER_SECOND = 1_000
