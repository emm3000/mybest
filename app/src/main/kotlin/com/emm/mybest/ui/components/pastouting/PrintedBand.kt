package com.emm.mybest.ui.components.pastouting

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.datetime.MONTH_ABBR_ES
import com.emm.mybest.core.datetime.shortEs
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.components.wristband.WristbandStrip
import com.emm.mybest.ui.components.wristband.fittedText
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.datetime.LocalDate

private val BAND_HEIGHT = 92.dp
private val OVERLAP = 8.dp
private val LEFT_MARGIN = 24.dp
private val RIGHT_MARGIN = 16.dp
private val HEADLINE_SIZE = 29.dp
private val DAY_SIZE = 13.dp
private const val HEADLINE_LENGTH = 5

@Composable
internal fun PrintedBand(
    headline: String,
    day: LocalDate,
    look: BandLook,
    share: Float,
    end: WristbandEnd,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    Spacer(
        modifier
            .fillMaxWidth()
            .height(BAND_HEIGHT - OVERLAP)
            .requiredHeight(BAND_HEIGHT)
            .rotate(look.tiltDegrees)
            .drawWithCache {
                val length = bandLength(share, screenWidth = size.width.toDp()).toPx()
                val strip = WristbandStrip(this, look.color, length, end, look.edgeSeed)
                val left = LEFT_MARGIN.toPx()
                val largest = WristbandType.number(HEADLINE_LENGTH).copy(fontSize = HEADLINE_SIZE.toSp())
                val maxWidth = length - left - RIGHT_MARGIN.toPx()
                val headlineText = fittedText(measurer, headline, largest, maxWidth)
                val dayText = measurer.measure(day.toPrint(), WristbandType.print.copy(fontSize = DAY_SIZE.toSp()))
                val top = (size.height - headlineText.size.height - dayText.size.height) / 2
                onDrawBehind {
                    strip.draw(this) {
                        drawText(headlineText, WristbandInk, Offset(left, top))
                        drawText(dayText, WristbandInk, Offset(left, top + headlineText.size.height))
                    }
                }
            },
    )
}

private fun LocalDate.toPrint(): String = "${dayOfWeek.shortEs()} $day ${MONTH_ABBR_ES.getValue(month.ordinal + 1)}"
