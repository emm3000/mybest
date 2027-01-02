package com.emm.mybest.features.settings.presentation.backup

import com.emm.mybest.core.flow.PendingRequest
import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.features.settings.presentation.SettingsEffect
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class BackupTransfer(
    private val exportDatabaseBackupUseCase: ExportDatabaseBackupUseCase,
    private val restoreDatabaseBackupUseCase: RestoreDatabaseBackupUseCase,
    private val appRestarter: AppRestarter,
) {

    private var isRestarting = false
    private val _isInProgress = MutableStateFlow(false)
    val isInProgress: StateFlow<Boolean> = _isInProgress.asStateFlow()
    val outcome = PendingRequest<SettingsEffect>()

    suspend fun exportOrRefusal(targetUri: String): SettingsEffect? = runAlone {
        val result = exportDatabaseBackupUseCase(targetUri)
        outcome.make(result.fold(onSuccess = ::toEffect, onFailure = { SettingsEffect.BackupExportFailed }))
    }

    suspend fun restoreOrRefusal(sourceUri: String): SettingsEffect? = runAlone {
        val result = restoreDatabaseBackupUseCase(sourceUri).getOrElse {
            return@runAlone outcome.make(SettingsEffect.BackupImportFailed)
        }
        when (result) {
            RestoreResult.RequiresRestart -> restartAfter(SettingsEffect.BackupRestored)
            RestoreResult.NotRestoredRequiresRestart -> restartAfter(SettingsEffect.BackupNotRestored)
            RestoreResult.OtherSchemaVersion -> outcome.make(SettingsEffect.BackupFromOtherVersion)
            RestoreResult.UnreadableFile -> outcome.make(SettingsEffect.BackupFileUnreadable)
        }
    }

    private suspend fun runAlone(transfer: suspend () -> Unit): SettingsEffect? {
        val isFree = _isInProgress.compareAndSet(expect = false, update = true)
        if (!isFree) return SettingsEffect.BackupInProgress
        outcome.drop()
        try {
            withContext(NonCancellable) { transfer() }
        } finally {
            _isInProgress.value = isRestarting
        }
        return null
    }

    private fun toEffect(result: ExportResult): SettingsEffect = when (result) {
        ExportResult.EXPORTED -> SettingsEffect.BackupExported
        ExportResult.DESTINATION_HAS_CONTENT -> SettingsEffect.BackupExportRefused
        ExportResult.INCOMPLETE_FILE_LEFT -> SettingsEffect.BackupExportLeftIncompleteFile
    }

    private fun restartAfter(result: SettingsEffect) {
        // The process dies on restart, so the user is told first
        outcome.make(result)
        isRestarting = true
        appRestarter.restart()
    }
}
