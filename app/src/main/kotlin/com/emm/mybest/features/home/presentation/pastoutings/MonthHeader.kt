package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.theme.WristbandType

private const val SPENT_WIDTH_SHARE = 0.86f
private const val COUNTS_ALPHA = 0.8f
private const val TRACK_ALPHA = 0.18f
private val SPENT_TOP_PADDING = 6.dp
private val COUNTS_TOP_PADDING = 4.dp
private val GOAL_TOP_PADDING = 20.dp
private val TRACK_TOP_PADDING = 10.dp
private val TRACK_HEIGHT = 8.dp

@Composable
internal fun MonthHeader(month: MonthState, goal: GoalState?, goalColor: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            BasicText(month.monthLabel, style = WristbandType.lead.copy(color = Color.White))
            FittedNumber(
                text = month.spentLabel,
                color = Color.White,
                modifier = Modifier.fillMaxWidth(SPENT_WIDTH_SHARE).padding(top = SPENT_TOP_PADDING),
            )
            BasicText(
                text = month.countsInWords(),
                modifier = Modifier.padding(top = COUNTS_TOP_PADDING),
                style = WristbandType.body.copy(color = Color.White.copy(alpha = COUNTS_ALPHA)),
            )
        }
        if (goal != null) GoalTrack(goal, goalColor, Modifier.padding(top = GOAL_TOP_PADDING))
    }
}

@Composable
private fun MonthState.countsInWords(): String {
    val outings = pluralStringResource(R.plurals.home_month_outings, outingCount, outingCount)
    val cleanEnds = pluralStringResource(R.plurals.home_month_clean_ends, cleanCount, cleanCount)
    return "$outings, $cleanEnds"
}

@Composable
private fun GoalTrack(goal: GoalState, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        BasicText(
            text = stringResource(R.string.home_goal, goal.name, goal.contributedLabel, goal.priceLabel),
            style = WristbandType.label.copy(color = Color.White),
        )
        Box(
            Modifier
                .padding(top = TRACK_TOP_PADDING)
                .fillMaxWidth()
                .height(TRACK_HEIGHT)
                .background(Color.White.copy(alpha = TRACK_ALPHA)),
        ) {
            Box(Modifier.fillMaxWidth(goal.share).height(TRACK_HEIGHT).background(color))
        }
    }
}
