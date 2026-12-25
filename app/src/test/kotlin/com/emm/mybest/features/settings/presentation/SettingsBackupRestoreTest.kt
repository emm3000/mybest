package com.emm.mybest.features.settings.presentation

import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.repository.UserPreferencesRepository
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtSummaryUseCase
import com.emm.mybest.features.settings.presentation.backup.BackupTransfer
import com.emm.mybest.features.settings.presentation.goals.GoalEditor
import com.emm.mybest.features.settings.presentation.links.LinkRowsSource
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeNotificationCaptureRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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

    private val preferencesRepository = mockk<UserPreferencesRepository>()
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
            userPreferencesRepository = preferencesRepository,
            linkRowsSource = LinkRowsSource(
                ObserveDebtSummaryUseCase(FakeDebtRepository()),
                FakePurchaseGoalRepository(),
                ObserveCaptureSummaryUseCase(FakeNotificationCaptureRepository()),
            ),
        )
    }

    @Test
    fun `importing a backup that needs a restart announces it was restored`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.RequiresRestart))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

        assertEquals(SettingsEffect.BackupRestored, viewModel.effect.first())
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
            viewModel.effect.collect { events += it }
        }

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupRestored, RESTART), events)
    }

    @Test
    fun `importing a backup from another schema version announces it cannot be restored`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.OtherSchemaVersion))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

        assertEquals(SettingsEffect.BackupFromOtherVersion, viewModel.effect.first())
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

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

        assertEquals(SettingsEffect.BackupImportFailed, viewModel.effect.first())
        advanceUntilIdle()
        verify(exactly = 0) { appRestarter.restart() }
    }

    @Test
    fun `a restore that fails after closing the database announces it once and then relaunches the app once`() =
        runTest {
            val events = mutableListOf<Any>()
            every { appRestarter.restart() } answers { events += RESTART }
            val viewModel = buildViewModel(Result.success(RestoreResult.NotRestoredRequiresRestart))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.effect.collect { events += it }
            }

            viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))
            advanceUntilIdle()

            assertEquals(listOf(SettingsEffect.BackupNotRestored, RESTART), events)
            verify(exactly = 1) { appRestarter.restart() }
        }

    @Test
    fun `a failed import without a message announces the import failed`() = runTest {
        val viewModel = buildViewModel(Result.failure(IllegalStateException()))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

        assertEquals(SettingsEffect.BackupImportFailed, viewModel.effect.first())
    }

    @Test
    fun `importing an unreadable file asks for a MyBest backup without relaunching`() = runTest {
        val viewModel = buildViewModel(Result.success(RestoreResult.UnreadableFile))

        viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

        assertEquals(SettingsEffect.BackupFileUnreadable, viewModel.effect.first())
        advanceUntilIdle()
        verify(exactly = 0) { appRestarter.restart() }
    }

    @Test
    fun `an import that fails for a reason other than the file announces the import failed without relaunching`() =
        runTest {
            val viewModel = buildViewModel(Result.failure(IOException("No space left on device")))

            viewModel.onIntent(SettingsIntent.OnImportBackup("content://backup"))

            assertEquals(SettingsEffect.BackupImportFailed, viewModel.effect.first())
            advanceUntilIdle()
            verify(exactly = 0) { appRestarter.restart() }
        }

    private companion object {
        const val RESTART = "restart"
    }
}
