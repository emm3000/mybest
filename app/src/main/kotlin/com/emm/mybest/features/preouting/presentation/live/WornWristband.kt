package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.components.wristband.WRISTBAND_HEIGHT
import com.emm.mybest.ui.components.wristband.Wristband
import com.emm.mybest.ui.components.wristband.WristbandEnd

private val TILT_ROOM = 20.dp
internal val WORN_WRISTBAND_HEIGHT = WRISTBAND_HEIGHT + TILT_ROOM * 2
private const val TILT_DEGREES = -3f
private const val START_OFFSET_IN_WIDTHS = -1.2f
private const val DAMPING = 0.66f
private const val STIFFNESS = 190f

@Composable
internal fun WornWristband(
    outingNumber: Long,
    returnTimeLabel: String,
    drinkLimit: Int,
    drinksLeft: Int,
    end: WristbandEnd,
    modifier: Modifier = Modifier,
) {
    val offsetInWidths = remember { Animatable(START_OFFSET_IN_WIDTHS) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        offsetInWidths.animateTo(0f, spring(DAMPING, STIFFNESS))
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    Wristband(
        outingNumber = outingNumber,
        returnTimeLabel = returnTimeLabel,
        drinkLimit = drinkLimit,
        drinksLeft = drinksLeft,
        end = end,
        modifier = modifier
            .padding(vertical = TILT_ROOM)
            .graphicsLayer {
                translationX = offsetInWidths.value * size.width
                rotationZ = TILT_DEGREES
            },
    )
}
