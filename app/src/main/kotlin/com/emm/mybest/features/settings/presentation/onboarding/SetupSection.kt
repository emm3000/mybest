package com.emm.mybest.features.settings.presentation.onboarding

import com.emm.mybest.features.settings.presentation.goals.GoalField
import com.emm.mybest.features.settings.presentation.goals.GoalRowState

enum class SetupSection(
    val fields: List<GoalField> = emptyList(),
    val hasMoneyRows: Boolean = false,
    val hasReminders: Boolean = false,
) {
    CHECKS(
        fields = listOf(
            GoalField.WEEKLY_GYM,
            GoalField.WEEKLY_DIET,
            GoalField.WEEKLY_ENGLISH,
            GoalField.WEEKLY_ALCOHOL,
        ),
    ),
    OUTINGS(fields = listOf(GoalField.MONTHLY_OUTING_LIMIT, GoalField.TYPICAL_OUTING_COST)),
    MONEY(hasMoneyRows = true),
    WEIGHT(fields = listOf(GoalField.TARGET_WEIGHT), hasReminders = true),
}

internal fun List<GoalRowState>.toSectionRows(): Map<SetupSection, List<GoalRowState>> {
    val rowsByField = associateBy { it.field }
    return SetupSection.entries.associateWith { section -> section.fields.mapNotNull(rowsByField::get) }
}
