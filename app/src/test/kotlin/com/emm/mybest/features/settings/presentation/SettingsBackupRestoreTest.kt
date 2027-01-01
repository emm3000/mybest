package com.emm.mybest.features.settings.presentation

import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.features.settings.presentation.backup.BackupTransfer
import com.emm.mybest.features.settings.presentation.goals.GoalEditor
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SettingsBackupRestoreTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val appRestarter = mockk<AppRestarter>(relaxUnitFun = true)

    private fun buildViewModel(restoreResult: Result<RestoreResult>): SettingsViewModel {
        val setupRepository = FakeSetupRepository()
        return SettingsViewModel(
            goalEditor = GoalEditor(
                ObserveSetupUseCase(setupRepository),
                UpdateSetupUseCase(setupRepository),
            ),
            reminderEditor = ReminderEditor(
                ObserveSetupUseCase(setupRepository),
                UpdateSetupUseCase(setupRepository),
            ),
            backupTransfer = BackupTransfer(
                exportDatabaseBackupUseCase = mockk<ExportDatabaseBackupUseCase>(),
                restoreDatabaseBackupUseCase = mockk<RestoreDatabaseBackupUseCase> {
                    coEvery { this@mockk.invoke(any()) } returns restoreResult
                },
                appRestarter = appRestarter,
            ),
        )
    }

    private fun TestScope.outcomesOf(viewModel: SettingsViewModel): List<SettingsEffect> {
        val outcomes = mutableListOf<SettingsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.backupOutcome.serveEach(outcomes::add)
        }
        return outcomes
    }

    @Test
    fun `importing a backup that needs a restart announces it was restored`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.RequiresRestart))
        val told = outcomesOf(viewModel)

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupRestored), told)
    }

    @Test
    fun `importing a backup that needs a restart relaunches the app once`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.RequiresRestart))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        verify(exactly = 1) { appRestarter.restart() }
    }

    @Test
    fun `the restored confirmation is announced before the app relaunches`() = runTest {
        val events = mutableListOf<Any>()
        every { appRestarter.restart() } answers { events += RESTART }
        val viewModel = buildViewModel(Result.success(RestoreResult.RequiresRestart))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.backupOutcome.serveEach { events += it }
        }

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupRestored, RESTART), events)
    }

    @Test
    fun `importing a backup from another schema version announces it cannot be restored`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.OtherSchemaVersion))
        val told = outcomesOf(viewModel)

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupFromOtherVersion), told)
    }

    @Test
    fun `importing a backup from another schema version does not relaunch the app`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.OtherSchemaVersion))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        verify(exactly = 0) { appRestarter.restart() }
    }

    @Test
    fun `a failed import announces the import failed and does not relaunch the app`() = runTest {
        val viewModel = buildViewModel(Result.failure(IllegalStateException("Invalid SQLite backup file")))
        val told = outcomesOf(viewModel)

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupImportFailed), told)
        verify(exactly = 0) { appRestarter.restart() }
    }

    @Test
    fun `a restore that fails after closing the database announces it once and then relaunches the app once`() =
        runTest {
            val events = mutableListOf<Any>()
            every { appRestarter.restart() } answers { events += RESTART }
            val viewModel = buildViewModel(Result.success(RestoreResult.NotRestoredRequiresRestart))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.backupOutcome.serveEach { events += it }
            }

            viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
            advanceUntilIdle()

            assertEquals(listOf(SettingsEffect.BackupNotRestored, RESTART), events)
            verify(exactly = 1) { appRestarter.restart() }
        }

    @Test
    fun `a failed import without a message announces the import failed`() = runTest {
        val viewModel = buildViewModel(Result.failure(IllegalStateException()))
        val told = outcomesOf(viewModel)

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupImportFailed), told)
    }

    @Test
    fun `importing an unreadable file asks for a MyBest backup without relaunching`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.UnreadableFile))
        val told = outcomesOf(viewModel)

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupFileUnreadable), told)
        verify(exactly = 0) { appRestarter.restart() }
    }

    @Test
    fun `an import that fails for a reason other than the file announces the import failed without relaunching`() =
        runTest {
            val viewModel = buildViewModel(Result.failure(IOException("No space left on device")))
            val told = outcomesOf(viewModel)

            viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
            advanceUntilIdle()

            assertEquals(listOf(SettingsEffect.BackupImportFailed), told)
            verify(exactly = 0) { appRestarter.restart() }
        }

    private companion object {
        const val RESTART = "restart"
    }
}
