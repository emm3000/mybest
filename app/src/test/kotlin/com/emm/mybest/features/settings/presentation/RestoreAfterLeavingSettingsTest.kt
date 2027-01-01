package com.emm.mybest.features.settings.presentation

import androidx.lifecycle.ViewModelStore
import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.features.settings.presentation.backup.BackupTransfer
import com.emm.mybest.features.settings.presentation.goals.GoalEditor
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.testing.FakeNotificationDismissals
import com.emm.mybest.testing.FakeReturnReminderStatuses
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val BACKUP = "content://backup"
private val FRIDAY = LocalDate(2026, 11, 6)

class RestoreAfterLeavingSettingsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = ViewModelStore()
    private val statuses = FakeReturnReminderStatuses()
    private var restarts = 0

    @Test
    fun `leaving Ajustes while the database is replaced still forgets the return reminder and restarts once`() = runTest {
        statuses.save(FRIDAY, ReturnReminderStatus.SHOWN)
        val backups = SwappingBackupRepository(StandardTestDispatcher(testScheduler), onSwap = settings::clear)

        openSettings(backups).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()

        assertEquals(
            "swaps, status, restarts",
            listOf(1, null, 1),
            listOf(backups.swaps, statuses.of(FRIDAY), restarts),
        )
    }

    private fun openSettings(backups: BackupRepository): SettingsViewModel {
        val setupRepository = FakeSetupRepository()
        val observeSetup = ObserveSetupUseCase(setupRepository)
        val updateSetup = UpdateSetupUseCase(setupRepository)
        val viewModel = SettingsViewModel(
            goalEditor = GoalEditor(observeSetup, updateSetup),
            reminderEditor = ReminderEditor(observeSetup, updateSetup),
            backupTransfer = BackupTransfer(
                exportDatabaseBackupUseCase = ExportDatabaseBackupUseCase(backups),
                restoreDatabaseBackupUseCase = RestoreDatabaseBackupUseCase(
                    backups,
                    statuses,
                    FakeNotificationDismissals(),
                    logFailure = { throw it },
                ),
                appRestarter = object : AppRestarter {
                    override fun restart() {
                        restarts++
                    }
                },
            ),
        )
        settings.put("settings", viewModel)
        return viewModel
    }
}

private class SwappingBackupRepository(
    private val io: CoroutineDispatcher,
    private val onSwap: () -> Unit,
) : BackupRepository {

    var swaps = 0
        private set

    override suspend fun exportDatabase(targetUri: String) = Result.success(ExportResult.EXPORTED)

    override suspend fun restoreDatabase(sourceUri: String): Result<RestoreResult> = runCatching {
        withContext(io) {
            swaps++
            onSwap()
            RestoreResult.RequiresRestart
        }
    }
}
