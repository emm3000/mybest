package com.emm.mybest.features.settings.presentation

sealed class SettingsEffect {
    object PreferenceSaveFailed : SettingsEffect()
    object GoalSaved : SettingsEffect()
    object GoalSaveFailed : SettingsEffect()
    object ReminderSaveFailed : SettingsEffect()
    object BackupExported : SettingsEffect()
    object BackupExportFailed : SettingsEffect()
    object BackupExportRefused : SettingsEffect()
    object BackupExportLeftIncompleteFile : SettingsEffect()
    object BackupRestored : SettingsEffect()
    object BackupFromOtherVersion : SettingsEffect()
    object BackupImportFailed : SettingsEffect()
    object BackupNotRestored : SettingsEffect()
    object BackupFileUnreadable : SettingsEffect()
}
