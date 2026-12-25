package com.emm.mybest.features.settings.presentation.goals

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.features.settings.presentation.SettingsRowValue

data class GoalRowState(
    val field: GoalField,
    @StringRes val labelRes: Int,
    val value: SettingsRowValue,
)

internal fun Setup.toGoalRows(): List<GoalRowState> =
    GoalField.entries.map { GoalRowState(field = it, labelRes = it.labelRes, value = it.valueIn(this)) }

private fun GoalField.valueIn(setup: Setup): SettingsRowValue {
    val input = inputIn(setup)
    if (input.isEmpty()) return SettingsRowValue.Resource(R.string.settings_goal_unset)
    return when (this) {
        GoalField.TARGET_WEIGHT -> SettingsRowValue.Resource(R.string.settings_goal_target_weight_value, input)
        GoalField.MONTHLY_OUTING_LIMIT -> SettingsRowValue.Text(input)
        GoalField.TYPICAL_OUTING_COST -> SettingsRowValue.Text(setup.typicalOutingCost?.formatPen().orEmpty())
        GoalField.WEEKLY_GYM,
        GoalField.WEEKLY_DIET,
        GoalField.WEEKLY_ENGLISH,
        GoalField.WEEKLY_ALCOHOL,
        -> SettingsRowValue.Plural(R.plurals.settings_goal_days_per_week, input.toInt())
    }
}
