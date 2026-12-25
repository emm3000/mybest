package com.emm.mybest.features.settings.presentation.goals

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.validation.WeightInputValidator

enum class GoalField {
    TARGET_WEIGHT,
    MONTHLY_OUTING_LIMIT,
    TYPICAL_OUTING_COST,
    WEEKLY_GYM,
    WEEKLY_DIET,
    WEEKLY_ENGLISH,
    WEEKLY_ALCOHOL,
}

@get:StringRes
internal val GoalField.labelRes: Int
    get() = when (this) {
        GoalField.TARGET_WEIGHT -> R.string.settings_goal_target_weight_label
        GoalField.MONTHLY_OUTING_LIMIT -> R.string.settings_goal_monthly_limit_label
        GoalField.TYPICAL_OUTING_COST -> R.string.settings_goal_typical_cost_label
        GoalField.WEEKLY_GYM -> R.string.settings_goal_weekly_gym_label
        GoalField.WEEKLY_DIET -> R.string.settings_goal_weekly_diet_label
        GoalField.WEEKLY_ENGLISH -> R.string.settings_goal_weekly_english_label
        GoalField.WEEKLY_ALCOHOL -> R.string.settings_goal_weekly_alcohol_label
    }

internal fun GoalField.inputIn(setup: Setup): String = when (this) {
    GoalField.TARGET_WEIGHT -> setup.targetWeightKg?.toString()?.removeSuffix(".0")
    GoalField.MONTHLY_OUTING_LIMIT -> setup.monthlyOutingLimit?.toString()
    GoalField.TYPICAL_OUTING_COST -> setup.typicalOutingCost?.toInput()
    GoalField.WEEKLY_GYM -> setup.weeklyTargets[DailyCheckType.GYM]?.toString()
    GoalField.WEEKLY_DIET -> setup.weeklyTargets[DailyCheckType.DIET]?.toString()
    GoalField.WEEKLY_ENGLISH -> setup.weeklyTargets[DailyCheckType.ENGLISH]?.toString()
    GoalField.WEEKLY_ALCOHOL -> setup.weeklyTargets[DailyCheckType.ALCOHOL]?.toString()
}.orEmpty()

private fun Money.toInput(): String {
    val soles = cents / Money.CENTS_PER_SOL
    val fraction = cents % Money.CENTS_PER_SOL
    return if (fraction == 0L) "$soles" else "$soles.%02d".format(fraction)
}

internal fun GoalField.withInputOrNull(setup: Setup, input: String): Setup? = when (this) {
    GoalField.TARGET_WEIGHT -> setup.withTargetWeight(input)
    GoalField.MONTHLY_OUTING_LIMIT -> setup.withMonthlyOutingLimit(input)
    GoalField.TYPICAL_OUTING_COST -> setup.withTypicalOutingCost(input)
    GoalField.WEEKLY_GYM -> setup.withWeeklyTarget(DailyCheckType.GYM, input)
    GoalField.WEEKLY_DIET -> setup.withWeeklyTarget(DailyCheckType.DIET, input)
    GoalField.WEEKLY_ENGLISH -> setup.withWeeklyTarget(DailyCheckType.ENGLISH, input)
    GoalField.WEEKLY_ALCOHOL -> setup.withWeeklyTarget(DailyCheckType.ALCOHOL, input)
}

private fun Setup.withTargetWeight(input: String): Setup? {
    val typed = input.trim()
    if (!WeightInputValidator.isValidWeightInput(typed)) return null
    return WeightInputValidator.parse(typed)?.let { copy(targetWeightKg = it) }
}

private fun Setup.withMonthlyOutingLimit(input: String): Setup? =
    input.trim().toIntOrNull()?.let { copy(monthlyOutingLimit = it) }

private fun Setup.withTypicalOutingCost(input: String): Setup? =
    Money.parseOrNull(input)?.let { copy(typicalOutingCost = it) }

private fun Setup.withWeeklyTarget(type: DailyCheckType, input: String): Setup? =
    input.trim().toIntOrNull()?.let { copy(weeklyTargets = weeklyTargets + (type to it)) }

internal fun GoalField.clearedIn(setup: Setup): Setup = when (this) {
    GoalField.TARGET_WEIGHT -> setup.copy(targetWeightKg = null)
    GoalField.MONTHLY_OUTING_LIMIT -> setup.copy(monthlyOutingLimit = null)
    GoalField.TYPICAL_OUTING_COST -> setup.copy(typicalOutingCost = null)
    GoalField.WEEKLY_GYM -> setup.withoutWeeklyTarget(DailyCheckType.GYM)
    GoalField.WEEKLY_DIET -> setup.withoutWeeklyTarget(DailyCheckType.DIET)
    GoalField.WEEKLY_ENGLISH -> setup.withoutWeeklyTarget(DailyCheckType.ENGLISH)
    GoalField.WEEKLY_ALCOHOL -> setup.withoutWeeklyTarget(DailyCheckType.ALCOHOL)
}

private fun Setup.withoutWeeklyTarget(type: DailyCheckType): Setup = copy(weeklyTargets = weeklyTargets - type)
