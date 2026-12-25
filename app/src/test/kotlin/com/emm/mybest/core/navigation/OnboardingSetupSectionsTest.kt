package com.emm.mybest.core.navigation

import com.emm.mybest.features.onboarding.presentation.OnboardingStep
import com.emm.mybest.features.settings.presentation.goals.GoalField
import com.emm.mybest.features.settings.presentation.onboarding.SetupSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingSetupSectionsTest {

    @Test
    fun `welcome step edits nothing`() {
        assertNull(OnboardingStep.WELCOME.toSetupSection())
    }

    @Test
    fun `each setup step maps to its own section`() {
        assertEquals(SetupSection.CHECKS, OnboardingStep.CHECKS.toSetupSection())
        assertEquals(SetupSection.OUTINGS, OnboardingStep.OUTINGS.toSetupSection())
        assertEquals(SetupSection.MONEY, OnboardingStep.MONEY.toSetupSection())
        assertEquals(SetupSection.WEIGHT, OnboardingStep.WEIGHT.toSetupSection())
    }

    @Test
    fun `every settings field is edited in exactly one onboarding step`() {
        val placed = OnboardingStep.entries.mapNotNull { it.toSetupSection() }.flatMap { it.fields }

        assertEquals(GoalField.entries.toSet(), placed.toSet())
        assertEquals(GoalField.entries.size, placed.size)
    }
}
