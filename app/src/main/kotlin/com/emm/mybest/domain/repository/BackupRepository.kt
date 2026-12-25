package com.emm.mybest.domain.repository

interface BackupRepository {
    suspend fun exportDatabase(targetUri: String): Result<ExportResult>
    suspend fun restoreDatabase(sourceUri: String): Result<RestoreResult>

    enum class ExportResult { EXPORTED, DESTINATION_HAS_CONTENT, INCOMPLETE_FILE_LEFT }
}
