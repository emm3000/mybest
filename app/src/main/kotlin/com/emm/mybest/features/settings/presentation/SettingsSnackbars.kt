package com.emm.mybest.features.settings.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun SettingsSnackbars(
    effects: Flow<SettingsEffect>,
    snackbarHostState: SnackbarHostState,
) {
    val savedMessage = stringResource(R.string.settings_goal_saved)
    val saveFailedMessage = stringResource(R.string.settings_goal_save_failed)
    val preferenceSaveFailedMessage = stringResource(R.string.settings_preference_save_failed)
    val backupMessages = mapOf(
        SettingsEffect.BackupExported to stringResource(R.string.settings_backup_exported),
        SettingsEffect.BackupExportFailed to stringResource(R.string.settings_backup_export_failed),
        SettingsEffect.BackupExportRefused to stringResource(R.string.settings_backup_export_refused),
        SettingsEffect.BackupExportLeftIncompleteFile to
            stringResource(R.string.settings_backup_export_left_incomplete_file),
        SettingsEffect.BackupRestored to stringResource(R.string.settings_backup_restored),
        SettingsEffect.BackupFromOtherVersion to stringResource(R.string.settings_backup_other_version),
        SettingsEffect.BackupImportFailed to stringResource(R.string.settings_backup_import_failed),
        SettingsEffect.BackupNotRestored to stringResource(R.string.settings_backup_not_restored),
        SettingsEffect.BackupFileUnreadable to stringResource(R.string.settings_backup_file_unreadable),
    )
    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            val message = when (effect) {
                is SettingsEffect.PreferenceSaveFailed -> preferenceSaveFailedMessage
                is SettingsEffect.GoalSaved -> savedMessage
                is SettingsEffect.GoalSaveFailed, is SettingsEffect.ReminderSaveFailed -> saveFailedMessage
                is SettingsEffect.BackupExported,
                is SettingsEffect.BackupExportFailed,
                is SettingsEffect.BackupExportRefused,
                is SettingsEffect.BackupExportLeftIncompleteFile,
                is SettingsEffect.BackupRestored,
                is SettingsEffect.BackupFromOtherVersion,
                is SettingsEffect.BackupImportFailed,
                is SettingsEffect.BackupNotRestored,
                is SettingsEffect.BackupFileUnreadable,
                -> backupMessages.getValue(effect)
            }
            snackbarHostState.showSnackbar(message)
        }
    }
}
