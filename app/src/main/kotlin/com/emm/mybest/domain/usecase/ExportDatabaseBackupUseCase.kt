package com.emm.mybest.domain.usecase

import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.BackupRepository.ExportResult

class ExportDatabaseBackupUseCase(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(targetUri: String): Result<ExportResult> {
        return backupRepository.exportDatabase(targetUri)
    }
}
