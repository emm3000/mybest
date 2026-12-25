package com.emm.mybest.core.navigation

import com.emm.mybest.features.onboarding.presentation.OnboardingStep
import com.emm.mybest.features.settings.presentation.onboarding.SetupSection

internal fun OnboardingStep.toSetupSection(): SetupSection? = when (this) {
    OnboardingStep.WELCOME -> null
    OnboardingStep.CHECKS -> SetupSection.CHECKS
    OnboardingStep.OUTINGS -> SetupSection.OUTINGS
    OnboardingStep.MONEY -> SetupSection.MONEY
    OnboardingStep.WEIGHT -> SetupSection.WEIGHT
}
