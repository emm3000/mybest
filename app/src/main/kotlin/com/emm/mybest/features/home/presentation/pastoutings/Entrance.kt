package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

private const val STAGGER_MS = 55L
private const val DAMPING = 0.74f
private const val STIFFNESS = 210f

@Composable
internal fun rememberEntrance(order: Int, isOpening: Boolean): State<Float> {
    val progress = remember { Animatable(if (isOpening) 0f else 1f) }
    LaunchedEffect(progress) {
        if (progress.value == 1f) return@LaunchedEffect
        if (areAnimationsOff()) return@LaunchedEffect progress.snapTo(1f)
        delay(order * STAGGER_MS)
        progress.animateTo(1f, spring(DAMPING, STIFFNESS))
    }
    return progress.asState()
}

private suspend fun areAnimationsOff(): Boolean =
    currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f
