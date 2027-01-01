package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import kotlin.random.Random

internal object WristbandFibre {

    private const val TILE_WIDTH = 720
    private const val TILE_HEIGHT = 480
    private const val STRANDS = 900
    private const val SEED = 11
    private const val LIGHT_STRAND_SHARE = 0.82f

    val brush: ShaderBrush by lazy {
        ShaderBrush(ImageShader(tile(), TileMode.Repeated, TileMode.Repeated))
    }

    private fun tile(): ImageBitmap {
        val image = ImageBitmap(TILE_WIDTH, TILE_HEIGHT)
        val canvas = Canvas(image)
        val random = Random(SEED)
        repeat(STRANDS) { canvas.drawStrand(random) }
        return image
    }

    private fun Canvas.drawStrand(random: Random) {
        val start = random.between(0f, TILE_WIDTH.toFloat())
        val top = random.between(0f, TILE_HEIGHT.toFloat())
        val length = random.between(from = 60f, until = 380f)
        val sag = random.between(from = -7f, until = 7f)
        val paint = strandPaint(random)
        listOf(start, start - TILE_WIDTH).forEach { x ->
            val strand = Path().apply {
                moveTo(x, top)
                quadraticTo(x1 = x + length / 2, y1 = top + sag, x2 = x + length, y2 = top + sag / 3)
            }
            drawPath(strand, paint)
        }
    }

    private fun strandPaint(random: Random): Paint {
        val isLight = random.nextFloat() < LIGHT_STRAND_SHARE
        val strength = random.between(from = 0.03f, until = 0.11f)
        return Paint().apply {
            style = PaintingStyle.Stroke
            strokeWidth = random.between(from = 1f, until = 4f)
            color = if (isLight) Color.White.copy(alpha = strength) else Color.Black.copy(alpha = strength / 2)
        }
    }

    private fun Random.between(from: Float, until: Float): Float = from + nextFloat() * (until - from)
}
