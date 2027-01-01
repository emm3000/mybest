package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType
import kotlin.math.ceil

internal class WristbandPrint(
    scope: CacheDrawScope,
    private val measurer: TextMeasurer,
    labels: WristbandLabels,
    private val color: Color,
    drinkLimit: Int,
    private val drinksLeft: Int,
) {
    private val width = scope.size.width
    private val mainWidth = width * (if (drinkLimit > 0) MAIN_SHARE else MAIN_SHARE_WITHOUT_TABS)
    private val tabWidth = with(scope) {
        if (drinkLimit > 0) minOf((width - mainWidth) / drinkLimit, MAX_TAB_WIDTH.toPx()) else 0f
    }
    val cutX: Float = mainWidth * CUT_SHARE
    private val lastTabEnd = mainWidth + tabWidth * drinksLeft
    private val number = scope.caption(labels.number)
    private val returnCaption = scope.caption(labels.returnCaption)
    private val returnTime = scope.fittedText(
        measurer = measurer,
        text = labels.returnTime,
        largest = with(scope) { WristbandType.number(length = 5).copy(fontSize = MAX_TIME_SIZE.toSp()) },
        maxWidth = mainWidth * TIME_SHARE,
    )
    private val numerals = List(drinkLimit) { index ->
        val numeral = "${index + 1}"
        val style = WristbandType.number(fontLengthFor(numeral))
        val largest = with(scope) { style.copy(fontSize = MAX_NUMERAL_SIZE.toSp()) }
        scope.fittedText(measurer, numeral, largest, maxWidth = tabWidth * NUMERAL_SHARE)
    }
    private val drinkCaption = scope.caption(labels.drinkCaption)
        .takeIf { it.size.width < tabWidth * DRINK_CAPTION_SHARE }
    private val perforationWidth = with(scope) { 2.dp.toPx() }
    private val perforation = with(scope) {
        PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))
    }
    private val tornTabs = List(drinkLimit - drinksLeft) { torn -> scope.recordTab(index = drinksLeft + torn) }

    val length: Float = with(scope) { if (lastTabEnd < width) lastTabEnd else width + OVERHANG.toPx() }

    fun draw(scope: DrawScope) = with(scope) {
        val left = LEFT_MARGIN.toPx()
        val margin = VERTICAL_MARGIN.toPx()
        drawText(number, WristbandInk, Offset(left, margin))
        drawText(returnTime, WristbandInk, Offset(left, (size.height - returnTime.size.height) / 2))
        drawText(returnCaption, WristbandInk, Offset(left, size.height - margin - returnCaption.size.height))
        repeat(drinksLeft) { index -> drawTab(index, tabStart(index)) }
    }

    fun drawFallingTab(scope: DrawScope, tab: FallingTab) = with(scope) {
        val seconds = tab.secondsFalling
        val layer = tornTabs[tab.index - drinksLeft]
        layer.translationX = tabStart(tab.index) + DRIFT_PER_SECOND.toPx() * seconds
        layer.translationY = dropAfter(seconds).toPx()
        layer.rotationZ = DEGREES_PER_SECOND * seconds
        drawLayer(layer)
    }

    private fun tabStart(index: Int): Float = mainWidth + tabWidth * index

    private fun dropAfter(seconds: Float): Dp = GRAVITY * (seconds * seconds) - JUMP_PER_SECOND * seconds

    private fun DrawScope.drawTab(index: Int, x: Float) {
        val numeral = numerals[index]
        val center = x + tabWidth / 2
        drawPerforation(x)
        drawText(
            numeral,
            WristbandInk,
            Offset(center - numeral.size.width / 2, (size.height - numeral.size.height) / 2),
        )
        if (drinkCaption == null) return
        val captionTop = size.height - VERTICAL_MARGIN.toPx() - drinkCaption.size.height
        drawText(drinkCaption, WristbandInk, Offset(center - drinkCaption.size.width / 2, captionTop))
    }

    private fun DrawScope.drawPerforation(x: Float) = drawLine(
        color = WristbandInk.copy(alpha = 0.55f),
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = perforationWidth,
        pathEffect = perforation,
    )

    private fun CacheDrawScope.recordTab(index: Int): GraphicsLayer {
        val layer = obtainGraphicsLayer()
        layer.record(size = Size(ceil(tabWidth), size.height).toIntSize()) {
            clipRect(right = tabWidth) {
                drawRect(color)
                drawRect(WristbandFibre.brush)
                drawTab(index, x = 0f)
            }
        }
        return layer
    }

    private fun CacheDrawScope.caption(text: String): TextLayoutResult =
        measurer.measure(text, WristbandType.print.copy(fontSize = CAPTION_SIZE.toSp()), softWrap = false)

    private companion object {
        const val MAIN_SHARE = 0.46f
        const val MAIN_SHARE_WITHOUT_TABS = 0.84f
        const val CUT_SHARE = 0.62f
        const val TIME_SHARE = 0.76f
        const val NUMERAL_SHARE = 0.62f
        const val DRINK_CAPTION_SHARE = 0.86f
        val MAX_TAB_WIDTH = 92.dp
        val MAX_TIME_SIZE = 58.dp
        val MAX_NUMERAL_SIZE = 50.dp
        val CAPTION_SIZE = 13.dp
        val LEFT_MARGIN = 24.dp
        val VERTICAL_MARGIN = 17.dp
        val OVERHANG = 14.dp
        const val DEGREES_PER_SECOND = 85f
        val DRIFT_PER_SECOND = 50.dp
        val JUMP_PER_SECOND = 150.dp
        val GRAVITY = 1_700.dp
    }
}

internal fun fontLengthFor(numeral: String): Int =
    if (numeral.length == 1) WIDE_FONT_LENGTH else NARROWEST_FONT_LENGTH

private const val WIDE_FONT_LENGTH = 6
private const val NARROWEST_FONT_LENGTH = 9
