package com.emm.mybest.features.checkin.presentation.result.arrival

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandType

internal val ARRIVAL_CARD_WIDTH = 360.dp
internal val ARRIVAL_CARD_HEIGHT = 450.dp
private const val PIXELS_PER_DP = 3f

private val GUTTER = 24.dp
private val VERTICAL_PADDING = 30.dp
private val TIME_TOP_PADDING = 10.dp
private val TIME_MAX_SIZE = 160.dp
private const val BAND_TILT_DEGREES = -3f
private const val SPACE_ABOVE_BAND = 1f
private const val SPACE_BELOW_BAND = 0.5f

@Composable
internal fun ArrivalCardDensity(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(PIXELS_PER_DP), content = content)
}

@Composable
internal fun ArrivalCard(outingNumber: Long, dayLabel: String, timeLabel: String, modifier: Modifier = Modifier) {
    val color = WristbandColor.ofOuting(outingNumber)
    Column(modifier.clipToBounds().background(color.ground).padding(vertical = VERTICAL_PADDING)) {
        BasicText(
            text = stringResource(R.string.arrival_card_title),
            modifier = Modifier.padding(horizontal = GUTTER),
            style = WristbandType.title.copy(color = Color.White),
        )
        FittedNumber(
            text = timeLabel,
            color = Color.White,
            modifier = Modifier.padding(start = GUTTER, top = TIME_TOP_PADDING, end = GUTTER),
            maxSize = TIME_MAX_SIZE,
        )
        Spacer(Modifier.weight(SPACE_ABOVE_BAND))
        ArrivalBand(
            color = color.fill,
            seed = outingNumber,
            dayLabel = dayLabel,
            modifier = Modifier.graphicsLayer { rotationZ = BAND_TILT_DEGREES },
        )
        Spacer(Modifier.weight(SPACE_BELOW_BAND))
    }
}

@Preview
@Composable
private fun ArrivalCardPreview() {
    ArrivalCardDensity {
        Box(Modifier.size(ARRIVAL_CARD_WIDTH, ARRIVAL_CARD_HEIGHT)) {
            ArrivalCard(1, "Miércoles 30 de septiembre", "12:30", Modifier.fillMaxSize())
        }
    }
}
