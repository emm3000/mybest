package com.emm.mybest.features.settings.presentation.goals

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.settings.presentation.SettingsIntent
import com.emm.mybest.ui.components.ButtonVariant
import com.emm.mybest.ui.components.HBottomSheet
import com.emm.mybest.ui.components.HButton
import com.emm.mybest.ui.components.HInput
import com.emm.mybest.ui.components.atelier.MicroLabel

private val SHEET_GUTTER = 28.dp
private val SHEET_GAP = 16.dp

@Composable
internal fun GoalInputSheet(
    draft: GoalDraft,
    onIntent: (SettingsIntent.GoalIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    HBottomSheet(onDismissRequest = { onIntent(SettingsIntent.OnGoalDismiss) }, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = SHEET_GUTTER, vertical = SHEET_GAP),
            verticalArrangement = Arrangement.spacedBy(SHEET_GAP),
        ) {
            MicroLabel(text = stringResource(draft.field.labelRes))
            HInput(
                value = draft.input,
                onValueChange = { onIntent(SettingsIntent.OnGoalInputChange(it)) },
                errorMessage = draft.error?.let { stringResource(it.messageRes) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SHEET_GAP)) {
                HButton(onClick = { onIntent(SettingsIntent.OnGoalSave) }) {
                    Text(stringResource(R.string.settings_goal_save))
                }
                HButton(onClick = { onIntent(SettingsIntent.OnGoalClear) }, variant = ButtonVariant.Outline) {
                    Text(stringResource(R.string.settings_goal_clear))
                }
            }
        }
    }
}

@get:StringRes
private val GoalInputError.messageRes: Int
    get() = when (this) {
        GoalInputError.INVALID_NUMBER -> R.string.settings_goal_error_invalid_number
        GoalInputError.OUT_OF_RANGE -> R.string.settings_goal_error_out_of_range
        GoalInputError.WEIGHT_OUT_OF_RANGE -> R.string.settings_goal_error_weight_out_of_range
        GoalInputError.NEGATIVE -> R.string.settings_goal_error_negative
    }
