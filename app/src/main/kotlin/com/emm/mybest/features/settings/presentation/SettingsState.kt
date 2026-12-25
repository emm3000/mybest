package com.emm.mybest.features.settings.presentation

import com.emm.mybest.domain.models.Setup
import com.emm.mybest.features.settings.presentation.goals.GoalRowState
import com.emm.mybest.features.settings.presentation.goals.GoalsState
import com.emm.mybest.features.settings.presentation.goals.toGoalRows
import com.emm.mybest.features.settings.presentation.links.CaptureRowState
import com.emm.mybest.features.settings.presentation.links.DebtsRowState
import com.emm.mybest.features.settings.presentation.links.PurchaseGoalRowState
import com.emm.mybest.features.settings.presentation.onboarding.SetupSection
import com.emm.mybest.features.settings.presentation.onboarding.toSectionRows
import com.emm.mybest.features.settings.presentation.reminders.ReminderField
import com.emm.mybest.features.settings.presentation.reminders.RemindersState
import com.emm.mybest.features.settings.presentation.reminders.toRemindersState

data class SettingsState(
    val goals: GoalsState = GoalsState(),
    val goalRows: List<GoalRowState> = Setup().toGoalRows(),
    val debts: DebtsRowState = DebtsRowState(),
    val purchaseGoal: PurchaseGoalRowState = PurchaseGoalRowState(),
    val capture: CaptureRowState = CaptureRowState(),
    val reminders: RemindersState = Setup().toRemindersState(),
    val openReminder: ReminderField? = null,
    val appVersionLabel: String = "",
) {
    val sectionRows: Map<SetupSection, List<GoalRowState>> = goalRows.toSectionRows()
}
