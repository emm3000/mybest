package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.domain.models.Setup

data class GoalsState(
    val setup: Setup = Setup(),
    val draft: GoalDraft? = null,
)
