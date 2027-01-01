package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val STAGGER_MS = 60L
private const val DAMPING = 0.82f
private const val STIFFNESS = 300f
private val TRAVEL = 26.dp

@Composable
internal fun Rise(order: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order * STAGGER_MS)
        progress.animateTo(1f, spring(DAMPING, STIFFNESS))
    }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1 - progress.value) * TRAVEL.toPx()
        },
    ) {
        content()
    }
}
