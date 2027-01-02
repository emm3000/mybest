package com.emm.mybest.features.settings.presentation.backup

import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.features.settings.presentation.SettingsEffect
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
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

    private suspend fun TestScope.outcomeOfExport(): SettingsEffect {
        backupTransfer.exportOrRefusal("content://backup")
        return outcomes().single()
    }

    private fun TestScope.outcomes(): List<SettingsEffect> {
        val outcomes = mutableListOf<SettingsEffect>()
        backgroundScope.launch { backupTransfer.outcome.serveEach(outcomes::add) }
        runCurrent()
        return outcomes
    }

    @Test
    fun `a finished export is announced`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.EXPORTED)

        assertEquals(SettingsEffect.BackupExported, outcomeOfExport())
    }

    @Test
    fun `a failed export is reported without its cause`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.failure(IOException("No space left on device"))

        assertEquals(SettingsEffect.BackupExportFailed, outcomeOfExport())
    }

    @Test
    fun `an export to a file with content is announced as refused`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.DESTINATION_HAS_CONTENT)

        assertEquals(SettingsEffect.BackupExportRefused, outcomeOfExport())
    }

    @Test
    fun `a failed export that leaves a cut file asks the user to delete it`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.success(ExportResult.INCOMPLETE_FILE_LEFT)

        assertEquals(SettingsEffect.BackupExportLeftIncompleteFile, outcomeOfExport())
    }

    @Test
    fun `a result nobody saw is not told once another export has started`() = runTest {
        coEvery { exportUseCase("content://backup") } returns Result.failure(IOException("No space left on device"))
        backupTransfer.exportOrRefusal("content://backup")
        val running = CompletableDeferred<Result<ExportResult>>()
        coEvery { exportUseCase("content://backup") } coAnswers { running.await() }

        backgroundScope.launch { backupTransfer.exportOrRefusal("content://backup") }
        runCurrent()
        val told = outcomes()
        assertEquals(emptyList<SettingsEffect>(), told)
        running.complete(Result.success(ExportResult.EXPORTED))
        runCurrent()

        assertEquals(listOf(SettingsEffect.BackupExported), told)
    }
}
