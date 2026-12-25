package com.emm.mybest.features.history.presentation.daydetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R

@Composable
internal fun WonNightDetail(wonNight: WonNightDetailState, modifier: Modifier = Modifier) {
    DetailLine(
        label = stringResource(R.string.history_detail_won_night_label),
        value = wonNight.message(),
        modifier = modifier,
    )
}

@Composable
private fun WonNightDetailState.message(): String = when (this) {
    is WonNightDetailState.Estimated -> stringResource(R.string.history_detail_won_night_estimate, amountLabel)
    WonNightDetailState.Unestimated -> stringResource(R.string.history_detail_won_night_no_estimate)
}
