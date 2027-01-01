package com.emm.mybest.ui.components.ticket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

@Composable
internal fun LimitStepper(
    label: String,
    value: String,
    stepDownDescription: String,
    stepUpDescription: String,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstValue = remember { value }
    var hasChanged by remember { mutableStateOf(false) }
    LaunchedEffect(value) { if (value != firstValue) hasChanged = true }
    Column(modifier) {
        BasicText(label, style = WristbandType.label.copy(color = WristbandInk))
        BasicText(
            text = value,
            modifier = Modifier.padding(top = 6.dp).semantics { if (hasChanged) liveRegion = LiveRegionMode.Polite },
            style = WristbandType.value.copy(color = WristbandInk),
            softWrap = false,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = WristbandType.value.fontSize),
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StepButton(stepDownDescription, isMore = false, onClick = { onStep(-1) })
            StepButton(stepUpDescription, isMore = true, onClick = { onStep(1) })
        }
    }
}

@Composable
private fun StepButton(description: String, isMore: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .size(52.dp)
            .border(2.dp, WristbandInk, RoundedCornerShape(6.dp))
            .clickable(role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StepSign(isMore)
    }
}

@Composable
private fun StepSign(isMore: Boolean) {
    Canvas(Modifier.size(18.dp)) {
        val stroke = 3.dp.toPx()
        drawLine(WristbandInk, Offset(0f, center.y), Offset(size.width, center.y), stroke, StrokeCap.Square)
        if (!isMore) return@Canvas
        drawLine(WristbandInk, Offset(center.x, 0f), Offset(center.x, size.height), stroke, StrokeCap.Square)
    }
}
