package com.emm.mybest.features.settings.presentation.goals

data class GoalDraft(
    val field: GoalField,
    val input: String,
    val error: GoalInputError? = null,
)
