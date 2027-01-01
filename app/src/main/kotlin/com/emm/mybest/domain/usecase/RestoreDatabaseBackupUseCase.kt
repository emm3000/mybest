package com.emm.mybest.domain.usecase

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.outing.NotificationDismissals
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult

class RestoreDatabaseBackupUseCase(
    private val backupRepository: BackupRepository,
    private val returnReminderStatuses: ReturnReminderStatuses,
    private val notificationDismissals: NotificationDismissals,
    private val logFailure: (Throwable) -> Unit,
) {
    suspend operator fun invoke(sourceUri: String): Result<RestoreResult> {
        val result = backupRepository.restoreDatabase(sourceUri)
        if (result.getOrNull() == RestoreResult.RequiresRestart) forgetReplacedOuting()
        return result
    }

    private suspend fun forgetReplacedOuting() {
        attempt { returnReminderStatuses.forget() }.onFailure(logFailure)
        attempt { notificationDismissals.forget() }.onFailure(logFailure)
    }
}
