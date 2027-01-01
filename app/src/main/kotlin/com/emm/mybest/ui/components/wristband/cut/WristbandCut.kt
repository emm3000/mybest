package com.emm.mybest.ui.components.wristband.cut

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Stable
class WristbandCut(
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback,
    private val onCut: () -> Unit,
) {
    private val centeringProgress = Animatable(0f)
    private val apartProgress = Animatable(0f)
    private val floodProgress = Animatable(0f)
    private var slide: Job? = null

    val centering: Float get() = centeringProgress.value
    val apart: Float get() = apartProgress.value
    val flood: Float get() = floodProgress.value
    var depth by mutableFloatStateOf(0f)
        private set
    var isFinished = false
        private set

    suspend fun center() {
        centeringProgress.animateTo(1f, spring(CENTERING_DAMPING, CENTERING_STIFFNESS))
    }

    suspend fun reset() {
        slide?.cancel()
        isFinished = false
        depth = 0f
        apartProgress.snapTo(0f)
        floodProgress.snapTo(0f)
        centeringProgress.animateTo(0f, spring(CENTERING_DAMPING, CENTERING_STIFFNESS))
    }

    fun deepen(share: Float) {
        if (isFinished) return
        slide?.cancel()
        val lastTick = tickAt(depth)
        depth = (depth + share).coerceIn(0f, 1f)
        if (tickAt(depth) != lastTick) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        if (depth == 1f) finish()
    }

    fun release() {
        if (isFinished) return
        if (depth > HALFWAY) return finish()
        slide = scope.launch { slideTo(0f) }
    }

    fun finish() {
        if (isFinished) return
        isFinished = true
        slide?.cancel()
        slide = scope.launch {
            slideTo(1f)
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            fallApart()
            onCut()
        }
    }

    private suspend fun slideTo(target: Float) {
        Animatable(depth).animateTo(target, spring(stiffness = SLIDE_STIFFNESS)) { depth = value.coerceIn(0f, 1f) }
    }

    private suspend fun fallApart() = coroutineScope {
        launch { apartProgress.animateTo(1f, tween(APART_MS, easing = FastOutLinearInEasing)) }
        launch { floodProgress.animateTo(1f, tween(FLOOD_MS, FLOOD_DELAY_MS, FastOutSlowInEasing)) }
    }

    private fun tickAt(depth: Float): Int = (depth * TICKS).toInt()

    private companion object {
        const val HALFWAY = 0.5f
        const val TICKS = 14
        const val CENTERING_DAMPING = 0.8f
        const val CENTERING_STIFFNESS = 220f
        const val SLIDE_STIFFNESS = 700f
        const val APART_MS = 620
        const val FLOOD_MS = 460
        const val FLOOD_DELAY_MS = 300
    }
}
