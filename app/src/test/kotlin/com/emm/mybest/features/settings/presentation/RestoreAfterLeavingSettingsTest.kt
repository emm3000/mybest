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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.CoroutineContext

private const val BACKUP = "content://backup"
private val FRIDAY = LocalDate(2026, 11, 6)

class RestoreAfterLeavingSettingsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val statuses = FakeReturnReminderStatuses()
    private val restarter = CountingRestarter()
    private val backups = SlowBackupRepository(StandardTestDispatcher(mainDispatcherRule.testDispatcher.scheduler))
    private val transfer = BackupTransfer(
        ExportDatabaseBackupUseCase(backups),
        RestoreDatabaseBackupUseCase(backups, statuses, FakeNotificationDismissals(), logFailure = { throw it }),
        restarter,
    )
    private val firstVisit = ViewModelStore()
    private val secondVisit = ViewModelStore()
    private val thirdVisit = ViewModelStore()

    @Test
    fun `leaving Ajustes while the database is replaced still forgets the return reminder and restarts once`() = runTest {
        statuses.save(FRIDAY, ReturnReminderStatus.SHOWN)
        openSettings(firstVisit).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()

        firstVisit.clear()
        backups.finishRestore(Result.success(RestoreResult.RequiresRestart))
        advanceUntilIdle()

        assertNull(statuses.of(FRIDAY))
        assertEquals(1, restarter.restarts)
    }

    @Test
    fun `back in Ajustes while a restore runs, neither an import nor an export starts and the user is told`() = runTest {
        openSettings(firstVisit).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()
        firstVisit.clear()

        val settings = openSettings(secondVisit)
        val told = messagesOf(settings)
        settings.onIntent(SettingsIntent.OnImportBackup(BACKUP))
        settings.onIntent(SettingsIntent.OnExportBackup(BACKUP))
        advanceUntilIdle()

        assertEquals(listOf("restore"), backups.calls)
        assertEquals(listOf(SettingsEffect.BackupInProgress, SettingsEffect.BackupInProgress), told)
    }

    @Test
    fun `back in Ajustes while a restore runs, a tap on the backup row is refused before any file is chosen`() = runTest {
        openSettings(firstVisit).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()
        firstVisit.clear()

        val settings = openSettings(secondVisit)
        val told = messagesOf(settings)
        backgroundScope.launch { settings.state.collect {} }
        advanceUntilIdle()
        assertTrue(settings.state.value.isBackupInProgress)
        settings.onIntent(SettingsIntent.OnBackupTapWhileInProgress)
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupInProgress), told)
    }

    @Test
    fun `between the replacement and the restart nothing else starts`() = runTest {
        val settings = openSettings(firstVisit)
        settings.onIntent(SettingsIntent.OnImportBackup(BACKUP))
        backups.finishRestore(Result.success(RestoreResult.RequiresRestart))
        advanceUntilIdle()

        settings.onIntent(SettingsIntent.OnExportBackup(BACKUP))
        advanceUntilIdle()

        assertEquals(listOf("restore"), backups.calls)
    }

    @Test
    fun `a restore that fails is told to the user who came back, and another one can start`() = runTest {
        openSettings(firstVisit).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()
        firstVisit.clear()
        val settings = openSettings(secondVisit)
        val told = messagesOf(settings)

        backups.finishRestore(Result.failure(IOException("No space left on device")))
        advanceUntilIdle()
        assertEquals(listOf(SettingsEffect.BackupImportFailed), told)
        settings.onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()

        assertEquals(listOf("restore", "restore"), backups.calls)
        assertEquals(0, restarter.restarts)
    }

    @Test
    fun `a restore that fails while the user is away is told once, when Ajustes is opened afterwards`() = runTest {
        openSettings(firstVisit).onIntent(SettingsIntent.OnImportBackup(BACKUP))
        advanceUntilIdle()
        firstVisit.clear()
        backups.finishRestore(Result.success(RestoreResult.OtherSchemaVersion))
        advanceUntilIdle()

        val told = messagesOf(openSettings(secondVisit))
        val toldAgain = messagesOf(openSettings(thirdVisit))
        advanceUntilIdle()

        assertEquals(listOf(SettingsEffect.BackupFromOtherVersion), told)
        assertEquals(emptyList<SettingsEffect>(), toldAgain)
    }

    private fun TestScope.messagesOf(settings: SettingsViewModel): List<SettingsEffect> {
        val messages = mutableListOf<SettingsEffect>()
        val eagerly = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(eagerly) { settings.effect.collect(messages::add) }
        backgroundScope.launch(eagerly) { settings.backupOutcome.serveEach(messages::add) }
        return messages
    }

    private fun openSettings(visit: ViewModelStore): SettingsViewModel {
        val setupRepository = FakeSetupRepository()
        val observeSetup = ObserveSetupUseCase(setupRepository)
        val updateSetup = UpdateSetupUseCase(setupRepository)
        return SettingsViewModel(
            goalEditor = GoalEditor(observeSetup, updateSetup),
            reminderEditor = ReminderEditor(observeSetup, updateSetup),
            backupTransfer = transfer,
        ).also { visit.put("settings", it) }
    }
}

private class CountingRestarter : AppRestarter {
    var restarts = 0
        private set

    override fun restart() {
        restarts++
    }
}

private class SlowBackupRepository(private val io: CoroutineContext) : BackupRepository {

    val calls = mutableListOf<String>()
    private val restored = CompletableDeferred<Result<RestoreResult>>()

    fun finishRestore(result: Result<RestoreResult>) {
        restored.complete(result)
    }

    override suspend fun exportDatabase(targetUri: String): Result<ExportResult> {
        calls += "export"
        return Result.success(ExportResult.EXPORTED)
    }

    override suspend fun restoreDatabase(sourceUri: String): Result<RestoreResult> = runCatching {
        withContext(io) {
            calls += "restore"
            restored.await().getOrThrow()
        }
    }
}
