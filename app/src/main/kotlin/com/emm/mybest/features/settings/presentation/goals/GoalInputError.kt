package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.validation.SetupValidationError

enum class GoalInputError {
    INVALID_NUMBER,
    OUT_OF_RANGE,
    WEIGHT_OUT_OF_RANGE,
    NEGATIVE,
}

internal fun SetupValidationError.toInputError(): GoalInputError = when (this) {
    is SetupValidationError.WeeklyTargetOutOfRange -> GoalInputError.OUT_OF_RANGE
    SetupValidationError.TargetWeightOutOfRange -> GoalInputError.WEIGHT_OUT_OF_RANGE
    SetupValidationError.NegativeMonthlyOutingLimit,
    SetupValidationError.NegativeTypicalOutingCost,
    -> GoalInputError.NEGATIVE
}

internal fun SetupValidationError.goalField(): GoalField = when (this) {
    is SetupValidationError.WeeklyTargetOutOfRange -> type.toGoalField()
    SetupValidationError.NegativeMonthlyOutingLimit -> GoalField.MONTHLY_OUTING_LIMIT
    SetupValidationError.TargetWeightOutOfRange -> GoalField.TARGET_WEIGHT
    SetupValidationError.NegativeTypicalOutingCost -> GoalField.TYPICAL_OUTING_COST
}

private fun DailyCheckType.toGoalField(): GoalField = when (this) {
    DailyCheckType.GYM -> GoalField.WEEKLY_GYM
    DailyCheckType.DIET -> GoalField.WEEKLY_DIET
    DailyCheckType.ENGLISH -> GoalField.WEEKLY_ENGLISH
    DailyCheckType.ALCOHOL -> GoalField.WEEKLY_ALCOHOL
}
