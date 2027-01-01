package com.emm.mybest.ui.components.wristband

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle

internal fun CacheDrawScope.fittedText(
    measurer: TextMeasurer,
    text: String,
    largest: TextStyle,
    maxWidth: Float,
): TextLayoutResult {
    val probe = measurer.measure(text, largest, softWrap = false)
    if (probe.size.width <= maxWidth) return probe
    val fittedSize = largest.fontSize.toDp() * (maxWidth / probe.size.width)
    return measurer.measure(text, largest.copy(fontSize = fittedSize.toSp()), softWrap = false)
}
