package com.emm.mybest.ui.components.ticket

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandWhite
import kotlinx.datetime.DayOfWeek

@Composable
internal fun WeekPunches(
    doneDays: Set<DayOfWeek>,
    today: DayOfWeek,
    print: Color,
    hole: Color,
    chadFall: () -> Float,
    modifier: Modifier = Modifier,
) {
    val punch by animateFloatAsState(
        targetValue = if (today in doneDays) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "punch",
    )
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        DayOfWeek.entries.forEach { day ->
            when (day) {
                today -> drawToday(centerOf(day), punch, print, hole)
                in doneDays -> drawCircle(hole, markRadius * PUNCH_SCALE, centerOf(day))
                else -> drawCircle(print, markRadius * DOT_SCALE, centerOf(day), alpha = 0.45f)
            }
        }
        val fall = chadFall()
        if (fall < 1f) drawChad(centerOf(today), fall)
    }
}

internal fun markDiameter(width: Float, height: Float): Float {
    val widthInMarks = DayOfWeek.entries.size + DayOfWeek.entries.lastIndex * GAP_SCALE
    return minOf(height, width / widthInMarks)
}

private val DrawScope.markRadius: Float
    get() = markDiameter(size.width, size.height) / 2

private fun DrawScope.centerOf(day: DayOfWeek): Offset {
    val step = (size.width - markRadius * 2) / DayOfWeek.entries.lastIndex
    return Offset(markRadius + step * day.ordinal, size.height / 2)
}

private fun DrawScope.drawToday(center: Offset, punch: Float, ring: Color, hole: Color) {
    val radius = markRadius
    val stroke = radius * RING_SCALE
    drawCircle(ring, radius - stroke / 2, center, alpha = (1 - punch).coerceIn(0f, 1f), style = Stroke(stroke))
    drawCircle(hole, radius * punch.coerceAtLeast(0f), center)
}

private fun DrawScope.drawChad(start: Offset, fall: Float) {
    val drop = Offset(x = 14.dp.toPx() * fall, y = 190.dp.toPx() * fall * fall - 26.dp.toPx() * fall)
    drawCircle(WristbandWhite, markRadius, start + drop, alpha = 1 - fall * fall * fall)
}

private const val PUNCH_SCALE = 0.9f
private const val DOT_SCALE = 0.36f
private const val RING_SCALE = 0.4f
private const val GAP_SCALE = 0.25f
