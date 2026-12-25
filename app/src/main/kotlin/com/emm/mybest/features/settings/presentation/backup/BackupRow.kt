package com.emm.mybest.features.settings.presentation.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import com.emm.mybest.features.settings.presentation.SettingsIntent
import com.emm.mybest.features.settings.presentation.SettingsRow

private const val BACKUP_FILE_NAME = "mybest-backup.db"
private const val BACKUP_MIME_TYPE = "application/octet-stream"
private const val ANY_MIME_TYPE = "*/*"

@Composable
internal fun BackupRow(
    onIntent: (SettingsIntent.BackupIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val exportFilePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
            if (uri != null) onIntent(SettingsIntent.OnExportBackup(uri.toString()))
        }
    val importFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onIntent(SettingsIntent.OnImportBackup(uri.toString()))
    }
    SettingsRow(
        label = stringResource(R.string.settings_backup_label),
        value = stringResource(R.string.settings_backup_export_value),
        onClick = { exportFilePicker.launch(BACKUP_FILE_NAME) },
        modifier = modifier,
        secondActionLabel = stringResource(R.string.settings_backup_import_extra),
        onSecondActionClick = { importFilePicker.launch(arrayOf(ANY_MIME_TYPE)) },
    )
}
