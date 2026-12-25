package com.emm.mybest.features.settings.presentation.backup

import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.features.settings.presentation.SettingsEffect

class BackupTransfer(
    private val exportDatabaseBackupUseCase: ExportDatabaseBackupUseCase,
    private val restoreDatabaseBackupUseCase: RestoreDatabaseBackupUseCase,
    private val appRestarter: AppRestarter,
) {

    suspend fun exportTo(targetUri: String): SettingsEffect = exportDatabaseBackupUseCase(targetUri).fold(
        onSuccess = { SettingsEffect.ShowMessage("Backup exportado correctamente") },
        onFailure = { SettingsEffect.ShowError(it.message ?: "No se pudo exportar el backup") },
    )

    suspend fun restoreFrom(sourceUri: String, announce: suspend (SettingsEffect) -> Unit) {
        val result = restoreDatabaseBackupUseCase(sourceUri).getOrElse {
            announce(SettingsEffect.BackupImportFailed)
            return
        }
        when (result) {
            RestoreResult.RequiresRestart -> announceThenRestart(SettingsEffect.BackupRestored, announce)
            RestoreResult.NotRestoredRequiresRestart -> announceThenRestart(SettingsEffect.BackupNotRestored, announce)
            RestoreResult.OtherSchemaVersion -> announce(SettingsEffect.BackupFromOtherVersion)
            RestoreResult.UnreadableFile -> announce(SettingsEffect.BackupFileUnreadable)
        }
    }

    private suspend fun announceThenRestart(outcome: SettingsEffect, announce: suspend (SettingsEffect) -> Unit) {
        // The process dies on restart, so the user is told first
        announce(outcome)
        appRestarter.restart()
    }
}
