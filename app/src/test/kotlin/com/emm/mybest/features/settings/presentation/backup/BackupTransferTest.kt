package com.emm.mybest.features.settings.presentation.backup

import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.features.settings.presentation.SettingsEffect
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class BackupTransferTest {

    private val exportUseCase = mockk<ExportDatabaseBackupUseCase>()
    private val backupTransfer = BackupTransfer(
        exportDatabaseBackupUseCase = exportUseCase,
        restoreDatabaseBackupUseCase = mockk<RestoreDatabaseBackupUseCase>(),
        appRestarter = mockk<AppRestarter>(),
    )

    @Test
    fun `a finished export is announced`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.EXPORTED)

        assertEquals(SettingsEffect.BackupExported, backupTransfer.exportTo("content://backup"))
    }

    @Test
    fun `a failed export is reported without its cause`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.failure(IOException("No space left on device"))

        assertEquals(SettingsEffect.BackupExportFailed, backupTransfer.exportTo("content://backup"))
    }

    @Test
    fun `an export to a file with content is announced as refused`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.DESTINATION_HAS_CONTENT)

        assertEquals(SettingsEffect.BackupExportRefused, backupTransfer.exportTo("content://backup"))
    }

    @Test
    fun `a failed export that leaves a cut file asks the user to delete it`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.INCOMPLETE_FILE_LEFT)

        assertEquals(SettingsEffect.BackupExportLeftIncompleteFile, backupTransfer.exportTo("content://backup"))
    }
}
