package com.emm.mybest.features.settings.presentation

import com.emm.mybest.features.settings.presentation.goals.GoalField
import com.emm.mybest.features.settings.presentation.reminders.ReminderField
import kotlinx.datetime.DayOfWeek

sealed class SettingsIntent {
    data class OnNotificationsToggle(val enabled: Boolean) : SettingsIntent()
    object OnReplayOnboarding : SettingsIntent()

    sealed class BackupIntent : SettingsIntent()
    data class OnExportBackup(val targetUri: String) : BackupIntent()
    data class OnImportBackup(val sourceUri: String) : BackupIntent()

    sealed class GoalIntent : SettingsIntent()
    data class OnGoalOpen(val field: GoalField) : GoalIntent()
    data class OnGoalInputChange(val input: String) : GoalIntent()
    object OnGoalSave : GoalIntent()
    object OnGoalClear : GoalIntent()
    object OnGoalDismiss : GoalIntent()

    sealed class ReminderIntent : SettingsIntent()
    data class OnReminderOpen(val field: ReminderField) : ReminderIntent()
    object OnReminderDismiss : ReminderIntent()
    data class OnReminderTimeChange(val hour: Int, val minute: Int) : ReminderIntent()
    data class OnWeighInDayChange(val day: DayOfWeek) : ReminderIntent()
    data class OnReminderClear(val field: ReminderField) : ReminderIntent()
    data class OnPhotoReminderToggle(val isEnabled: Boolean) : ReminderIntent()
}
