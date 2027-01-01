package com.emm.mybest.features.preouting.presentation.cut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import kotlin.math.abs
import kotlin.math.sin

private const val SNIPS = 16f
private const val CLOSED_DEGREES = 15f
private const val OPENING_DEGREES = 17f
private val SCISSORS_SIZE = 64.dp
private val BLADE_WIDTH = 3.6.dp
private val RING_WIDTH = 3.2.dp
private val PIN_RADIUS = 1.6.dp

@Composable
internal fun Scissors(depth: () -> Float, modifier: Modifier = Modifier) {
    Spacer(
        modifier.size(SCISSORS_SIZE).drawWithCache {
            val ring = Stroke(RING_WIDTH.toPx())
            onDrawBehind {
                val opening = CLOSED_DEGREES + OPENING_DEGREES * abs(sin(depth() * SNIPS))
                drawCircle(Color.White)
                drawBlade(degrees = opening, side = 1, ring)
                drawBlade(degrees = -opening, side = -1, ring)
                drawCircle(Color.White, radius = PIN_RADIUS.toPx())
            }
        },
    )
}

private fun DrawScope.drawBlade(degrees: Float, side: Int, ring: Stroke) = rotate(degrees) {
    val width = BLADE_WIDTH.toPx()
    drawLine(WristbandInk, center, center + Offset(0f, 22.dp.toPx()), width, StrokeCap.Round)
    drawLine(WristbandInk, center, center + Offset(side * 2.dp.toPx(), -8.dp.toPx()), width, StrokeCap.Round)
    drawCircle(
        color = WristbandInk,
        radius = 5.6.dp.toPx(),
        center = center + Offset(side * 4.dp.toPx(), -14.dp.toPx()),
        style = ring,
    )
}

@Preview
@Composable
private fun ScissorsPreview() {
    Row(Modifier.background(WristbandColor.ORANGE.ground).padding(24.dp)) {
        Scissors(depth = { 0f })
        Scissors(depth = { 0.5f }, modifier = Modifier.padding(start = 24.dp))
    }
}
