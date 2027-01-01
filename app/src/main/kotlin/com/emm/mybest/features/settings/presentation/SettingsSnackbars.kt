package com.emm.mybest.features.settings.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import com.emm.mybest.core.flow.PendingRequest
import com.emm.mybest.core.flow.ServeWhileResumed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
internal fun SettingsSnackbars(
    effects: Flow<SettingsEffect>,
    backupOutcome: PendingRequest<SettingsEffect>,
    snackbarHostState: SnackbarHostState,
) {
    val savedMessage = stringResource(R.string.settings_goal_saved)
    val saveFailedMessage = stringResource(R.string.settings_goal_save_failed)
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
        SettingsEffect.BackupInProgress to stringResource(R.string.settings_backup_in_progress),
    )
    val messageOf: (SettingsEffect) -> String = { effect ->
        when (effect) {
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
            is SettingsEffect.BackupInProgress,
            -> backupMessages.getValue(effect)
        }
    }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        effects.collectLatest { effect -> snackbarHostState.showSnackbar(messageOf(effect)) }
    }
    ServeWhileResumed(backupOutcome) { outcome ->
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(messageOf(outcome)) }
    }
}
