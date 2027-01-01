package com.emm.mybest.ui.components.pastouting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.components.wristband.Wristband
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.datetime.LocalTime

private val GUTTER = 24.dp
private val FIRST_WORD_MAX_SIZE = 210.dp
private val TILT_ROOM = 22.dp
private val BODY_TOP_PADDING = 20.dp
private val SAMPLE_RETURN_TIME = LocalTime(hour = 2, minute = 0)
private const val SAMPLE_DRINKS = 3
private const val TILT_DEGREES = -4f
private const val BODY_ALPHA = 0.84f

@Composable
fun PastOutingsEmptyState(
    nextOutingNumber: Long,
    modifier: Modifier = Modifier,
    wristbandModifier: Modifier = Modifier,
) {
    Column(modifier) {
        WristbandBetweenWords(nextOutingNumber, wristbandModifier)
        BasicText(
            text = stringResource(R.string.past_outings_empty_body),
            modifier = Modifier.padding(start = GUTTER, top = BODY_TOP_PADDING, end = GUTTER),
            style = WristbandType.body.copy(color = Color.White.copy(alpha = BODY_ALPHA)),
        )
    }
}

@Composable
private fun WristbandBetweenWords(
    nextOutingNumber: Long,
    wristbandModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    val goOut = stringResource(R.string.past_outings_empty_go_out)
    val withoutRegrets = stringResource(R.string.past_outings_empty_without_regrets)
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = "$goOut $withoutRegrets"
            heading()
        },
    ) {
        FittedNumber(goOut, Color.White, Modifier.padding(horizontal = GUTTER), maxSize = FIRST_WORD_MAX_SIZE)
        Wristband(
            outingNumber = nextOutingNumber,
            returnTimeLabel = SAMPLE_RETURN_TIME.formatTwelveHourClock(),
            drinkLimit = SAMPLE_DRINKS,
            drinksLeft = SAMPLE_DRINKS,
            end = WristbandEnd.CLEAN,
            modifier = wristbandModifier.padding(vertical = TILT_ROOM).rotate(TILT_DEGREES),
        )
        FittedNumber(withoutRegrets, Color.White, Modifier.padding(horizontal = GUTTER))
    }
}

@Preview
@Composable
private fun PastOutingsEmptyStatePreview() {
    Box(Modifier.background(WristbandColor.ofOuting(1).ground).verticalScroll(rememberScrollState())) {
        PastOutingsEmptyState(nextOutingNumber = 1, modifier = Modifier.padding(vertical = 64.dp))
    }
}
