package com.emm.mybest.ui.components.wristband

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandType

@Composable
fun FittedNumber(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    maxSize: Dp = DEFAULT_MAX_SIZE,
    sizedFor: String = text,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val style = remember(sizedFor.length) { WristbandType.number(sizedFor.length) }
        val fontSize = remember(sizedFor, constraints.maxWidth, maxSize, density) {
            with(density) {
                val largest = measurer.measure(sizedFor, style.copy(fontSize = maxSize.toSp()), softWrap = false)
                val scale = (constraints.maxWidth / largest.size.width.toFloat()).coerceAtMost(1f)
                (maxSize * scale).toSp()
            }
        }
        BasicText(
            text = text,
            style = style.copy(color = color, fontSize = fontSize, lineHeight = LINE_HEIGHT),
            overflow = TextOverflow.Visible,
            softWrap = false,
            maxLines = 1,
        )
    }
}

private val DEFAULT_MAX_SIZE = 148.dp
private val LINE_HEIGHT = 0.92.em

@Preview
@Composable
private fun FittedNumberPreview() {
    Column(
        modifier = Modifier.background(WristbandColor.ORANGE.ground).padding(horizontal = 24.dp, vertical = 64.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        FittedNumber("S/ 80", Color.White)
        FittedNumber("S/ 1,250", Color.White)
        FittedNumber("S/ 1,234.50", Color.White)
    }
}
