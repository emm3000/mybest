package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandInk

fun Modifier.perforatedTop(): Modifier = drawBehind {
    drawPerforation(Offset.Zero, Offset(size.width, 0f))
}

fun Modifier.perforatedTop(ground: Color): Modifier = perforatedTop().drawBehind {
    drawCircle(ground, radius = PUNCH_RADIUS.toPx(), center = Offset.Zero)
    drawCircle(ground, radius = PUNCH_RADIUS.toPx(), center = Offset(size.width, 0f))
}

fun Modifier.perforatedStart(): Modifier = drawBehind {
    drawPerforation(Offset.Zero, Offset(0f, size.height))
}

private fun DrawScope.drawPerforation(start: Offset, end: Offset) = drawLine(
    color = WristbandInk.copy(alpha = 0.5f),
    start = start,
    end = end,
    strokeWidth = 2.dp.toPx(),
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
)

private val PUNCH_RADIUS = 11.dp
