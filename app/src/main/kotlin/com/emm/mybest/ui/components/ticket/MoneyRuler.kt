package com.emm.mybest.ui.components.ticket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandInk
import kotlin.math.abs
import kotlin.math.ceil

@Composable
internal fun MoneyRuler(dial: MoneyDial, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(44.dp)) {
        val reach = ceil(center.x / NOTCH_WIDTH.toPx()).toInt()
        val first = (dial.position.toInt() - reach).coerceAtLeast(MoneyDial.FIRST_NOTCH.toInt())
        val last = (dial.position.toInt() + reach + 1).coerceAtMost(MoneyDial.LAST_NOTCH.toInt())
        for (notch in first..last) drawNotch(notch, dial.position)
        drawNeedle()
    }
}

private fun DrawScope.drawNotch(notch: Int, position: Float) {
    val x = center.x + (notch - position) * NOTCH_WIDTH.toPx()
    val isMajor = notch % NOTCHES_PER_MAJOR == 0
    val length = size.height * (if (isMajor) 0.62f else 0.36f)
    val fade = 1 - abs(x - center.x) / (size.width * 0.56f)
    drawLine(
        color = WristbandInk.copy(alpha = (0.75f * fade).coerceIn(0f, 1f)),
        start = Offset(x, size.height - length),
        end = Offset(x, size.height),
        strokeWidth = (if (isMajor) 2.5f else 1.8f).dp.toPx(),
    )
}

private fun DrawScope.drawNeedle() = drawLine(
    color = WristbandInk,
    start = Offset(center.x, 0f),
    end = Offset(center.x, size.height),
    strokeWidth = 5.dp.toPx(),
)

internal val NOTCH_WIDTH = 13.dp
private const val NOTCHES_PER_MAJOR = 5
