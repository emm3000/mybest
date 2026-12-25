package com.emm.mybest.features.history.presentation.daydetail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.domain.models.RelapseReason
import com.emm.mybest.features.history.presentation.labelRes
import com.emm.mybest.ui.components.LimitOutcomeState
import com.emm.mybest.ui.components.message

@Composable
internal fun OutingDetail(outing: OutingDetailState, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        DetailLine(
            label = stringResource(R.string.history_detail_outing_label),
            value = stringResource(outing.kind.labelRes()),
        )
        if (outing.isPendingCheckIn) PendingCheckInLine()
        outing.spentLabel?.let { SpentLine(spentLabel = it) }
        outing.outcomes.forEach { OutcomeLine(outcome = it) }
        outing.mood?.let { MoodLine(mood = it) }
        outing.relapseReasons.forEach { ReasonLine(reason = it) }
    }
}

@Composable
private fun PendingCheckInLine() {
    DetailLine(
        label = stringResource(R.string.history_detail_spent_label),
        value = stringResource(R.string.history_detail_check_in_pending),
    )
}

@Composable
private fun SpentLine(spentLabel: String) {
    DetailLine(label = stringResource(R.string.history_detail_spent_label), value = spentLabel)
}

@Composable
private fun OutcomeLine(outcome: LimitOutcomeState) {
    DetailLine(
        label = stringResource(outcome.kind.labelRes()),
        value = outcome.message(),
        tone = outcome.tone(),
    )
}

@StringRes
private fun LimitKind.labelRes(): Int = when (this) {
    LimitKind.MONEY -> R.string.history_detail_limit_money
    LimitKind.DRINKS -> R.string.history_detail_limit_drinks
    LimitKind.RETURN_TIME -> R.string.history_detail_limit_return_time
}

private fun LimitOutcomeState.tone(): DetailLineTone = when (this) {
    is LimitOutcomeState.Kept -> DetailLineTone.KEPT
    is LimitOutcomeState.MoneyExceeded,
    is LimitOutcomeState.DrinksExceeded,
    is LimitOutcomeState.ReturnTimeExceeded,
    -> DetailLineTone.ALERT
}

@Composable
private fun MoodLine(mood: Int) {
    DetailLine(
        label = stringResource(R.string.history_detail_mood_label),
        value = stringResource(R.string.history_detail_mood_value, mood),
    )
}

@Composable
private fun ReasonLine(reason: RelapseReason) {
    DetailLine(
        label = stringResource(R.string.history_detail_relapse_label),
        value = stringResource(reason.labelRes()),
        tone = DetailLineTone.ALERT,
    )
}
