package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.features.checkin.presentation.result.arrival.ShareArrivalButton
import com.emm.mybest.features.checkin.presentation.result.leftover.LeftoverBlock
import com.emm.mybest.features.checkin.presentation.result.leftover.LeftoverState
import com.emm.mybest.ui.components.HSnackbarHost
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.components.wristband.perforatedTop
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val GUTTER = 24.dp
private val TOP_PADDING = 16.dp
private val BOTTOM_PADDING = 12.dp
private val HEADLINE_TOP_PADDING = 44.dp
private val LEFTOVER_TOP_PADDING = 12.dp
private val MARKS_TOP_PADDING = 26.dp
private val COSTLIEST_HOUR_VERTICAL_PADDING = 18.dp

@Composable
internal fun OutingResultContent(
    result: OutingResultState,
    onIntent: (OutingResultIntent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    DarkStatusBarIcons()
    Column(
        modifier
            .fillMaxSize()
            .wristbandMaterial(WristbandColor.ofOuting(result.outingNumber).fill)
            .systemBarsPadding()
            .padding(start = GUTTER, top = TOP_PADDING, end = GUTTER, bottom = BOTTOM_PADDING),
    ) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BasicText(result.dayLabel, style = WristbandType.label.copy(color = WristbandInk))
                HeadlineBlock(result.headline, Modifier.padding(top = HEADLINE_TOP_PADDING))
                if (result.leftover != null) {
                    Rise(order = 2, modifier = Modifier.padding(top = LEFTOVER_TOP_PADDING)) {
                        LeftoverBlock(result.leftover, onIntent)
                    }
                }
                if (result.marks.isNotEmpty()) Marks(result.marks)
                if (result.costliestHour != null) CostliestHourLine(result.costliestHour)
            }
            HSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
        if (result.arrivalTimeLabel != null) {
            ShareArrivalButton(result.outingNumber, result.dayLabel, result.arrivalTimeLabel, onIntent)
        }
        QuietButton(stringResource(R.string.check_in_result_done), WristbandInk, onDone)
    }
}

@Composable
private fun Marks(marks: List<LimitMark>) {
    Rise(order = 3, modifier = Modifier.padding(top = MARKS_TOP_PADDING)) {
        Column {
            marks.forEach { LimitMarkRow(it) }
            Box(Modifier.fillMaxWidth().perforatedTop())
        }
    }
}

@Composable
private fun CostliestHourLine(hour: CostliestHourLabels) {
    Rise(order = 4, modifier = Modifier.padding(vertical = COSTLIEST_HOUR_VERTICAL_PADDING)) {
        BasicText(
            text = stringResource(R.string.outing_result_costliest_hour, hour.start, hour.end, hour.amount),
            style = WristbandType.body.copy(color = WristbandInk),
        )
    }
}

private val kept = OutingResultState(
    outingNumber = 1,
    dayLabel = "Viernes 6 de noviembre",
    headline = ResultHeadline.Left("S/ 95"),
    leftover = LeftoverState.Keep("Viaje a Cusco"),
    marks = listOf(
        LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 25", isKept = true)),
        LimitMark(LimitKind.DRINKS, "3", RecordedValue("1", isKept = true)),
        LimitMark(LimitKind.RETURN_TIME, "2:00", RecordedValue("1:40", isKept = true)),
    ),
    costliestHour = null,
    arrivalTimeLabel = "1:40",
)

private val overTheMoney = kept.copy(
    outingNumber = 2,
    headline = ResultHeadline.Over("S/ 30", daysToReturn = null),
    leftover = null,
    marks = listOf(
        LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 150", isKept = false)),
        LimitMark(LimitKind.DRINKS, "3", RecordedValue("5", isKept = false)),
        LimitMark(LimitKind.RETURN_TIME, "2:00", RecordedValue("1:40", isKept = true)),
    ),
    costliestHour = CostliestHourLabels("11:00", "12:00", "S/ 60"),
)

@Preview
@Composable
private fun OutingResultKeptPreview() {
    OutingResultContent(kept, onIntent = {}, onDone = {})
}

@Preview
@Composable
private fun OutingResultLeftoverKeptPreview() {
    val leftover = LeftoverState.Kept("S/ 305", "S/ 900", "Viaje a Cusco")
    OutingResultContent(kept.copy(leftover = leftover), onIntent = {}, onDone = {})
}

@Preview
@Composable
private fun OutingResultWithoutGoalPreview() {
    OutingResultContent(kept.copy(leftover = LeftoverState.ChooseGoal), onIntent = {}, onDone = {})
}

@Preview
@Composable
private fun OutingResultOverPreview() {
    OutingResultContent(overTheMoney, onIntent = {}, onDone = {})
}

@Preview
@Composable
private fun OutingResultWithoutReturnTimePreview() {
    val withoutReturnTime = kept.marks.dropLast(1) + LimitMark(LimitKind.RETURN_TIME, "2:00", recorded = null)
    val cutInTheDaytime = kept.copy(marks = withoutReturnTime, arrivalTimeLabel = null)
    OutingResultContent(cutInTheDaytime, onIntent = {}, onDone = {})
}

@Preview
@Composable
private fun OutingResultUnplannedPreview() {
    val unplanned = kept.copy(
        outingNumber = 3,
        headline = ResultHeadline.Unplanned("S/ 200"),
        leftover = null,
        marks = emptyList(),
        arrivalTimeLabel = null,
    )
    OutingResultContent(unplanned, onIntent = {}, onDone = {})
}

@Preview(fontScale = 2f)
@Composable
private fun OutingResultLargeFontPreview() {
    OutingResultContent(overTheMoney, onIntent = {}, onDone = {})
}
