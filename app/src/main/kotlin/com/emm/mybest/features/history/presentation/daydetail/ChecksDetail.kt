package com.emm.mybest.features.history.presentation.daydetail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import com.emm.mybest.ui.components.checkLabelRes
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun ChecksDetail(checks: ImmutableList<CheckDetailState>, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        checks.forEach { check ->
            DetailLine(
                label = stringResource(checkLabelRes(check.type)),
                value = stringResource(check.answer.labelRes()),
            )
        }
    }
}

@StringRes
private fun CheckAnswer.labelRes(): Int = when (this) {
    CheckAnswer.YES -> R.string.history_detail_check_yes
    CheckAnswer.NO -> R.string.history_detail_check_no
    CheckAnswer.UNRECORDED -> R.string.history_detail_check_unrecorded
}
