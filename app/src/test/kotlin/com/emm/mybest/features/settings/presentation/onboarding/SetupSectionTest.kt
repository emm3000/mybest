package com.emm.mybest.features.settings.presentation.onboarding

import com.emm.mybest.features.settings.presentation.goals.GoalField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupSectionTest {

    @Test
    fun `checks section holds the four weekly targets`() {
        assertEquals(
            listOf(
                GoalField.WEEKLY_GYM,
                GoalField.WEEKLY_DIET,
                GoalField.WEEKLY_ENGLISH,
                GoalField.WEEKLY_ALCOHOL,
            ),
            SetupSection.CHECKS.fields,
        )
    }

    @Test
    fun `outings section holds the monthly limit and the typical cost`() {
        assertEquals(
            listOf(GoalField.MONTHLY_OUTING_LIMIT, GoalField.TYPICAL_OUTING_COST),
            SetupSection.OUTINGS.fields,
        )
    }

    @Test
    fun `weight section holds the target weight and the reminders`() {
        assertEquals(listOf(GoalField.TARGET_WEIGHT), SetupSection.WEIGHT.fields)
        assertTrue(SetupSection.WEIGHT.hasReminders)
    }

    @Test
    fun `money section holds no goal fields but the debts and purchase goal rows`() {
        assertEquals(emptyList<GoalField>(), SetupSection.MONEY.fields)
        assertTrue(SetupSection.MONEY.hasMoneyRows)
        assertFalse(SetupSection.MONEY.hasReminders)
    }

    @Test
    fun `every settings field appears in exactly one section`() {
        val placed = SetupSection.entries.flatMap { it.fields }

        assertEquals(GoalField.entries.toSet(), placed.toSet())
        assertEquals(GoalField.entries.size, placed.size)
    }

    @Test
    fun `only the money section shows the money rows and only the weight section the reminders`() {
        assertEquals(listOf(SetupSection.MONEY), SetupSection.entries.filter { it.hasMoneyRows })
        assertEquals(listOf(SetupSection.WEIGHT), SetupSection.entries.filter { it.hasReminders })
    }
}
