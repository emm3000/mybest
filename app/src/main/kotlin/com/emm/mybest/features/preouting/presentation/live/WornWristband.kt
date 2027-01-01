package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.preouting.presentation.cut.Scissors
import com.emm.mybest.ui.components.wristband.WRISTBAND_HEIGHT
import com.emm.mybest.ui.components.wristband.Wristband
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.components.wristband.cut.WristbandCut

private val GRIP_ROOM = 34.dp
internal val WORN_WRISTBAND_HEIGHT = WRISTBAND_HEIGHT + GRIP_ROOM * 2
private const val TILT_DEGREES = -3f
private const val START_OFFSET_IN_WIDTHS = -1.2f
private const val DAMPING = 0.66f
private const val STIFFNESS = 190f
private const val DRAG_SHARE_TO_CUT = 0.72f
private val SCISSORS_TRAVEL = WRISTBAND_HEIGHT + 20.dp
private const val MIDDLE = 0.5f
private const val SCISSORS_FADE_SPEED = 3

@Composable
internal fun WornWristband(
    outingNumber: Long,
    returnTimeLabel: String,
    drinkLimit: Int,
    drinksLeft: Int,
    end: WristbandEnd,
    cut: WristbandCut,
    isCutting: Boolean,
    modifier: Modifier = Modifier,
) {
    val offsetInWidths = remember { Animatable(START_OFFSET_IN_WIDTHS) }
    val haptic = LocalHapticFeedback.current
    val cutLabel = stringResource(R.string.cut_action)
    val dragToCut = with(LocalDensity.current) { (WORN_WRISTBAND_HEIGHT * DRAG_SHARE_TO_CUT).toPx() }
    LaunchedEffect(Unit) {
        offsetInWidths.animateTo(0f, spring(DAMPING, STIFFNESS))
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(WORN_WRISTBAND_HEIGHT)
            .draggable(
                state = rememberDraggableState { delta -> cut.deepen(delta / dragToCut) },
                orientation = Orientation.Vertical,
                enabled = isCutting,
                onDragStopped = { cut.release() },
            )
            .graphicsLayer {
                translationX = offsetInWidths.value * size.width
                rotationZ = TILT_DEGREES
            }
            .semantics(mergeDescendants = true) {
                if (!isCutting) return@semantics
                onClick(cutLabel) {
                    cut.finish()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Wristband(outingNumber, returnTimeLabel, drinkLimit, drinksLeft, end, cut = cut)
        CuttingScissors(cut, isCutting)
    }
}

@Composable
private fun CuttingScissors(cut: WristbandCut, isCutting: Boolean, modifier: Modifier = Modifier) {
    val visibility by animateFloatAsState(if (isCutting) 1f else 0f, label = "scissors")
    Scissors(
        depth = { cut.depth },
        modifier = modifier.graphicsLayer {
            alpha = visibility * (1 - cut.apart * SCISSORS_FADE_SPEED).coerceAtLeast(0f)
            translationY = (cut.depth - MIDDLE) * SCISSORS_TRAVEL.toPx()
        },
    )
}

@Composable
internal fun rememberWristbandCut(isCutting: Boolean, onCut: () -> Unit): WristbandCut {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnCut by rememberUpdatedState(onCut)
    val cut = remember { WristbandCut(scope, haptic) { currentOnCut() } }
    LaunchedEffect(isCutting) { if (isCutting) cut.center() else cut.reset() }
    return cut
}
