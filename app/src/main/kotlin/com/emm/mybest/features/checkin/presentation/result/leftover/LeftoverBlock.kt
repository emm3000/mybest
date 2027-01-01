package com.emm.mybest.features.checkin.presentation.result.leftover

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.checkin.presentation.result.OutingResultIntent
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val BUTTON_SHAPE = RoundedCornerShape(6.dp)
private val BUTTON_BORDER = 2.dp
private val BUTTON_MIN_HEIGHT = 50.dp
private val BUTTON_HORIZONTAL_PADDING = 18.dp
private val BUTTON_VERTICAL_PADDING = 12.dp

@Composable
internal fun LeftoverBlock(
    leftover: LeftoverState,
    onIntent: (OutingResultIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (leftover) {
        LeftoverState.ChooseGoal -> OutlineButton(
            text = stringResource(R.string.outing_result_choose_goal),
            onClick = { onIntent(OutingResultIntent.OnChooseGoalClick) },
            modifier = modifier,
        )
        is LeftoverState.Keep -> OutlineButton(
            text = stringResource(R.string.outing_result_keep_leftover, leftover.goalName),
            onClick = { onIntent(OutingResultIntent.OnKeepLeftoverClick) },
            modifier = modifier,
        )
        is LeftoverState.Kept -> BasicText(
            text = stringResource(
                R.string.outing_result_leftover_kept,
                leftover.contributedLabel,
                leftover.priceLabel,
                leftover.goalName,
            ),
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = WristbandType.body.copy(color = WristbandInk),
        )
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(BUTTON_SHAPE)
            .border(BUTTON_BORDER, WristbandInk, BUTTON_SHAPE)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = BUTTON_MIN_HEIGHT)
            .padding(horizontal = BUTTON_HORIZONTAL_PADDING, vertical = BUTTON_VERTICAL_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = WristbandType.label.copy(color = WristbandInk, textAlign = TextAlign.Center))
    }
}
