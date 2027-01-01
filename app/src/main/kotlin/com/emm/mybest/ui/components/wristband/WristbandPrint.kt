package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

internal class WristbandPrint(
    scope: CacheDrawScope,
    private val measurer: TextMeasurer,
    labels: WristbandLabels,
    drinkLimit: Int,
    private val drinksLeft: Int,
) {
    private val width = scope.size.width
    private val mainWidth = width * (if (drinkLimit > 0) MAIN_SHARE else MAIN_SHARE_WITHOUT_TABS)
    private val tabWidth = with(scope) {
        if (drinkLimit > 0) minOf((width - mainWidth) / drinkLimit, MAX_TAB_WIDTH.toPx()) else 0f
    }
    private val lastTabEnd = mainWidth + tabWidth * drinksLeft
    private val number = scope.caption(labels.number)
    private val returnCaption = scope.caption(labels.returnCaption)
    private val returnTime = scope.fitted(
        text = labels.returnTime,
        style = WristbandType.number(length = 5),
        maxWidth = mainWidth * TIME_SHARE,
        maxSize = MAX_TIME_SIZE,
    )
    private val numerals = List(drinksLeft) { index ->
        scope.fitted("${index + 1}", WristbandType.number(length = 6), tabWidth * NUMERAL_SHARE, MAX_NUMERAL_SIZE)
    }
    private val drinkCaption = scope.caption(labels.drinkCaption)
        .takeIf { it.size.width < tabWidth * DRINK_CAPTION_SHARE }

    val length: Float = with(scope) { if (lastTabEnd < width) lastTabEnd else width + OVERHANG.toPx() }

    fun draw(scope: DrawScope) = with(scope) {
        val left = LEFT_MARGIN.toPx()
        val margin = VERTICAL_MARGIN.toPx()
        drawText(number, WristbandInk, Offset(left, margin))
        drawText(returnTime, WristbandInk, Offset(left, (size.height - returnTime.size.height) / 2))
        drawText(returnCaption, WristbandInk, Offset(left, size.height - margin - returnCaption.size.height))
        numerals.forEachIndexed { index, numeral -> drawTab(numeral, x = mainWidth + tabWidth * index) }
    }

    private fun DrawScope.drawTab(numeral: TextLayoutResult, x: Float) {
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
        strokeWidth = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx())),
    )

    private fun CacheDrawScope.caption(text: String): TextLayoutResult =
        measurer.measure(text, WristbandType.print.copy(fontSize = CAPTION_SIZE.toSp()), softWrap = false)

    private fun CacheDrawScope.fitted(
        text: String,
        style: TextStyle,
        maxWidth: Float,
        maxSize: Dp,
    ): TextLayoutResult {
        val probe = measurer.measure(text, style.copy(fontSize = maxSize.toSp()), softWrap = false)
        val scale = (maxWidth / probe.size.width).coerceAtMost(1f)
        return measurer.measure(text, style.copy(fontSize = (maxSize * scale).toSp()), softWrap = false)
    }

    private companion object {
        const val MAIN_SHARE = 0.46f
        const val MAIN_SHARE_WITHOUT_TABS = 0.84f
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
    }
}
