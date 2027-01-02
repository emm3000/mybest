package com.emm.mybest.features.checkin.presentation.result.arrival

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.components.wristband.WristbandStrip
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val BAND_HEIGHT = 104.dp
private val PRINT_MARGIN = 24.dp
private val SECOND_STRIP_DROP = 12.dp
private val BRAND_SIZE = 31.dp
private val DAY_SIZE = 14.dp
private const val BRAND_FONT_LENGTH = 5
private const val PRINTED_STRIP_SHARE = 0.60f
private const val SECOND_STRIP_SHARE = 0.29f

@Composable
internal fun ArrivalBand(color: Color, seed: Long, dayLabel: String, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val brand = stringResource(R.string.app_name).uppercase()
    Spacer(
        modifier.fillMaxWidth().height(BAND_HEIGHT).drawWithCache {
            val printed = WristbandStrip(this, color, size.width * PRINTED_STRIP_SHARE, WristbandEnd.CLEAN, seed)
            val second = WristbandStrip(this, color, size.width * SECOND_STRIP_SHARE, WristbandEnd.CLEAN, seed + 1)
            val brandStyle = WristbandType.number(BRAND_FONT_LENGTH).copy(fontSize = BRAND_SIZE.toSp())
            val brandText = measurer.measure(brand, brandStyle)
            val dayText = measurer.measure(dayLabel, WristbandType.label.copy(fontSize = DAY_SIZE.toSp()))
            val left = PRINT_MARGIN.toPx()
            val top = (size.height - brandText.size.height - dayText.size.height) / 2
            onDrawBehind {
                printed.draw(this) {
                    drawText(brandText, WristbandInk, Offset(left, top))
                    drawText(dayText, WristbandInk, Offset(left, top + brandText.size.height))
                }
                translate(top = SECOND_STRIP_DROP.toPx()) {
                    scale(scaleX = -1f, scaleY = 1f) { second.draw(this) {} }
                }
            }
        },
    )
}
