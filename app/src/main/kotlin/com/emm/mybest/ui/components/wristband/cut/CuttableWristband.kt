package com.emm.mybest.ui.components.wristband.cut

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.components.wristband.WristbandPrint
import com.emm.mybest.ui.components.wristband.WristbandStrip
import com.emm.mybest.ui.theme.WristbandInk

internal class CuttableWristband(
    scope: CacheDrawScope,
    private val print: WristbandPrint,
    private val strip: WristbandStrip,
) {
    private val cutX = print.cutX
    private val shiftToCenter = scope.size.width / 2 - cutX
    private val cutLineWidth = with(scope) { 3.dp.toPx() }
    private val cutLine = with(scope) { PathEffect.dashPathEffect(floatArrayOf(11.dp.toPx(), 7.dp.toPx())) }
    private val left = Half(side = -1, degreesApart = 16f)
    private val right = Half(side = 1, degreesApart = 30f)

    fun shiftAt(centering: Float): Float = centering * shiftToCenter

    fun draw(scope: DrawScope, centering: Float, depth: Float, apart: Float) = with(scope) {
        if (depth == 0f) {
            drawWhole(centering)
        } else {
            drawHalf(left, centering, depth, apart)
            drawHalf(right, centering, depth, apart)
        }
    }

    private fun DrawScope.drawWhole(centering: Float) {
        strip.draw(this, lightShift = shiftAt(centering)) { print.draw(this) }
        if (centering <= 0f) return
        drawLine(
            color = WristbandInk.copy(alpha = centering.coerceAtMost(1f)),
            start = Offset(cutX, 0f),
            end = Offset(cutX, size.height),
            strokeWidth = cutLineWidth,
            pathEffect = cutLine,
        )
    }

    private fun DrawScope.drawHalf(half: Half, centering: Float, depth: Float, apart: Float) {
        half.openTo(depth, drawScope = this)
        val drift = half.side * apart * DRIFT.toPx()
        val drop = apart * apart * DROP.toPx()
        withTransform({
            translate(left = drift, top = drop)
            rotate(
                degrees = half.side * (DEGREES_OPEN * depth + half.degreesApart * apart),
                pivot = Offset(cutX + half.side * size.width * PIVOT_SHARE, size.height / 2),
            )
        }) {
            clipPath(half.outline) { drawWhole(centering) }
        }
    }

    private inner class Half(val side: Int, val degreesApart: Float) {
        val outline = Path()

        fun openTo(depth: Float, drawScope: DrawScope) = with(drawScope) {
            val far = cutX + side * size.width * REACH_IN_WIDTHS
            val margin = MARGIN.toPx()
            outline.rewind()
            outline.moveTo(far, -margin)
            outline.lineTo(cutX + side * GAP.toPx() * depth, -margin)
            outline.lineTo(cutX, size.height * depth)
            outline.lineTo(cutX, size.height + margin)
            outline.lineTo(far, size.height + margin)
            outline.close()
        }
    }

    private companion object {
        const val DEGREES_OPEN = 1.6f
        const val PIVOT_SHARE = 0.36f
        const val REACH_IN_WIDTHS = 3
        val GAP = 8.dp
        val MARGIN = 40.dp
        val DRIFT = 80.dp
        val DROP = 1_000.dp
    }
}
