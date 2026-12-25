package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Setup
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalFieldTest {

    @Test
    fun `a saved goal reads as the user would type it`() {
        val setup = Setup(targetWeightKg = 70f, typicalOutingCost = Money(12_050))

        assertEquals("70", GoalField.TARGET_WEIGHT.inputIn(setup))
        assertEquals("120.50", GoalField.TYPICAL_OUTING_COST.inputIn(setup))
    }

    @Test
    fun `an unset goal reads as empty input`() {
        assertEquals(List(GoalField.entries.size) { "" }, GoalField.entries.map { it.inputIn(Setup()) })
    }

    @Test
    fun `no goal accepts input that is not a number`() {
        assertEquals(
            List(GoalField.entries.size) { null },
            GoalField.entries.map { it.withInputOrNull(Setup(), "abc") },
        )
    }
}
