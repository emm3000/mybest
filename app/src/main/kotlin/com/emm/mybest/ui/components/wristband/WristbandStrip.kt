package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath

internal class WristbandStrip(scope: CacheDrawScope, private val color: Color, length: Float, lean: Float) {

    private val bleed = scope.size.width
    private val origin = Offset(-bleed, 0f)
    private val area = Size(bleed + maxOf(length + lean, length - lean), scope.size.height)
    private val outline = Path().apply {
        moveTo(-bleed, 0f)
        lineTo(length + lean, 0f)
        lineTo(length - lean, scope.size.height)
        lineTo(-bleed, scope.size.height)
        close()
    }
    private val shade = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.30f),
        0.18f to Color.Transparent,
        0.46f to Color.White.copy(alpha = 0.15f),
        0.78f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.16f),
        startX = 0f,
        endX = length,
    )

    fun draw(scope: DrawScope, print: () -> Unit) = with(scope) {
        clipPath(outline) {
            drawRect(color, origin, area)
            drawRect(WristbandFibre.brush, origin, area)
            drawRect(shade, origin, area)
            print()
        }
    }
}
