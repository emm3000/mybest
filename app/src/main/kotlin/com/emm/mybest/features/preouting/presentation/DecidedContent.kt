package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.components.wristband.Wristband
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandType

private val AMOUNT_TOP_PADDING = 28.dp
private val WRISTBAND_GAP = 48.dp
private val NOTE_TOP_PADDING = 12.dp

@Composable
internal fun WentOutContent(
    outingNumber: Long,
    limits: PreOutingDecisionState.PlannedLimits?,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.pre_outing_went_out)
    TitledGround(title, WristbandColor.ofOuting(outingNumber).ground, modifier) {
        if (limits == null) return@TitledGround
        LabeledAmount(stringResource(R.string.pre_outing_went_out_money), limits.moneyLabel)
        Spacer(Modifier.height(WRISTBAND_GAP))
        Wristband(
            outingNumber = outingNumber,
            returnTimeLabel = limits.returnTimeLabel,
            drinkLimit = limits.drinks,
            drinksLeft = limits.drinks,
        )
        Spacer(Modifier.height(WRISTBAND_GAP))
    }
}

@Composable
internal fun StayedInContent(nextOutingNumber: Long, estimateLabel: String?, modifier: Modifier = Modifier) {
    val noteRes = if (estimateLabel == null) R.string.pre_outing_won_night else R.string.pre_outing_won_night_added
    TitledGround(
        title = stringResource(R.string.pre_outing_stayed_in),
        ground = WristbandColor.ofOuting(nextOutingNumber).ground,
        modifier = modifier,
    ) {
        if (estimateLabel != null) LabeledAmount(stringResource(R.string.pre_outing_stayed_in_saved), estimateLabel)
        BasicText(
            text = stringResource(noteRes),
            modifier = Modifier
                .padding(horizontal = GROUND_GUTTER)
                .padding(top = NOTE_TOP_PADDING, bottom = GROUND_GUTTER),
            style = WristbandType.body.copy(color = Color.White),
        )
    }
}

@Composable
private fun LabeledAmount(label: String, amountLabel: String) {
    Column(Modifier.padding(horizontal = GROUND_GUTTER).padding(top = AMOUNT_TOP_PADDING)) {
        BasicText(label, style = WristbandType.lead.copy(color = Color.White))
        FittedNumber(amountLabel, Color.White)
    }
}

@Preview
@Composable
private fun WentOutContentPreview() {
    WentOutContent(outingNumber = 1, limits = PreOutingDecisionState.PlannedLimits("S/ 120", drinks = 3, "2:00"))
}

@Preview
@Composable
private fun StayedInContentPreview() {
    StayedInContent(nextOutingNumber = 2, estimateLabel = "S/ 380")
}

@Preview
@Composable
private fun StayedInContentWithoutEstimatePreview() {
    StayedInContent(nextOutingNumber = 2, estimateLabel = null)
}
