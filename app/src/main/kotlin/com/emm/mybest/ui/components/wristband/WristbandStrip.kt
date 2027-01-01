package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import kotlin.random.Random

internal class WristbandStrip(
    scope: CacheDrawScope,
    private val color: Color,
    private val length: Float,
    private val end: WristbandEnd,
    seed: Long,
) {
    private val bleed = scope.size.width
    private val edge = when (end) {
        WristbandEnd.CLEAN -> scope.cleanEdge(seed)
        WristbandEnd.TORN -> scope.tornEdge(seed)
    }
    private val origin = Offset(-bleed, 0f)
    private val area = Size(bleed + edge.maxOf { it.x }, scope.size.height)
    private val outline = Path().apply {
        moveTo(-bleed, 0f)
        edge.fastForEach { lineTo(it.x, it.y) }
        lineTo(-bleed, scope.size.height)
        close()
    }
    private val tear = Path().apply {
        moveTo(edge.first().x, edge.first().y)
        edge.fastForEach { lineTo(it.x, it.y) }
    }
    private val tearColor = lerp(color, Color.White, TEAR_LIGHTNESS)
    private val tearStroke = Stroke(with(scope) { TEAR_WIDTH.toPx() })
    private val shade = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.30f),
        0.18f to Color.Transparent,
        0.46f to Color.White.copy(alpha = 0.15f),
        0.78f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.16f),
        startX = 0f,
        endX = length,
    )

    inline fun draw(scope: DrawScope, lightShift: Float = 0f, print: DrawScope.() -> Unit) = with(scope) {
        clipPath(outline) {
            drawRect(color, origin, area)
            drawRect(WristbandFibre.brush, origin, area)
            translate(left = -lightShift) {
                drawRect(shade, origin, area.copy(width = area.width + lightShift.coerceAtLeast(0f)))
            }
            print()
            if (end == WristbandEnd.TORN) drawPath(tear, tearColor, style = tearStroke)
        }
    }

    private fun CacheDrawScope.cleanEdge(seed: Long): List<Offset> {
        val lean = ((seed * LEAN_STRIDE).mod(LEAN_STEPS) - LEAN_STEPS / 2).dp.toPx()
        return listOf(Offset(length + lean, 0f), Offset(length - lean, size.height))
    }

    private fun CacheDrawScope.tornEdge(seed: Long): List<Offset> {
        val random = Random(seed)
        val waves = List(WAVES + 1) { random.around(WAVE_WIDTH.toPx()) }
        return List(TEETH + 1) { tooth ->
            val along = tooth * WAVES / TEETH.toFloat()
            val wave = along.toInt().coerceAtMost(WAVES - 1)
            val drift = lerp(waves[wave], waves[wave + 1], along - wave)
            Offset(length + drift + random.around(TOOTH_WIDTH.toPx()), size.height * tooth / TEETH)
        }
    }

    private fun Random.around(width: Float): Float = nextFloat() * width - width / 2

    private companion object {
        const val LEAN_STRIDE = 37
        const val LEAN_STEPS = 9
        const val TEETH = 26
        const val WAVES = 6
        const val TEAR_LIGHTNESS = 0.7f
        val WAVE_WIDTH = 15.dp
        val TOOTH_WIDTH = 5.dp
        val TEAR_WIDTH = 4.dp
    }
}
