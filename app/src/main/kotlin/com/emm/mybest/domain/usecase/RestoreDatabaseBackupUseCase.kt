package com.emm.mybest.domain.usecase

import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult

class RestoreDatabaseBackupUseCase(
    private val backupRepository: BackupRepository,
    private val returnReminderStatuses: ReturnReminderStatuses,
) {
    suspend operator fun invoke(sourceUri: String): Result<RestoreResult> {
        val result = backupRepository.restoreDatabase(sourceUri)
        if (result.getOrNull() == RestoreResult.RequiresRestart) returnReminderStatuses.forget()
        return result
    }
}
