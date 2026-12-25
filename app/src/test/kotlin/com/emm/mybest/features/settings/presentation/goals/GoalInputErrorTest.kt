package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.validation.SetupValidationError
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalInputErrorTest {

    @Test
    fun `every check type maps to the weekly field of that type`() {
        val expected = mapOf(
            DailyCheckType.GYM to GoalField.WEEKLY_GYM,
            DailyCheckType.DIET to GoalField.WEEKLY_DIET,
            DailyCheckType.ENGLISH to GoalField.WEEKLY_ENGLISH,
            DailyCheckType.ALCOHOL to GoalField.WEEKLY_ALCOHOL,
        )

        assertEquals(expected.keys, DailyCheckType.entries.toSet())
        DailyCheckType.entries.forEach { type ->
            assertEquals(expected.getValue(type), SetupValidationError.WeeklyTargetOutOfRange(type).goalField())
        }
    }

    @Test
    fun `non weekly errors keep mapping to their fields`() {
        assertEquals(GoalField.MONTHLY_OUTING_LIMIT, SetupValidationError.NegativeMonthlyOutingLimit.goalField())
        assertEquals(GoalField.TARGET_WEIGHT, SetupValidationError.TargetWeightOutOfRange.goalField())
        assertEquals(GoalField.TYPICAL_OUTING_COST, SetupValidationError.NegativeTypicalOutingCost.goalField())
    }
}
