package com.emm.mybest.features.settings.presentation

import com.emm.mybest.domain.repository.AppRestarter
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
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SettingsReplayOnboardingFailureTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val preferencesRepository = mockk<UserPreferencesRepository> {
        coEvery { updateOnboardingCompleted(any()) } throws IOException("disk full")
    }

    private fun buildViewModel(setupRepository: FakeSetupRepository = FakeSetupRepository()) = SettingsViewModel(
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
            restoreDatabaseBackupUseCase = mockk<RestoreDatabaseBackupUseCase>(),
            appRestarter = mockk<AppRestarter>(relaxUnitFun = true),
        ),
        userPreferencesRepository = preferencesRepository,
        linkRowsSource = LinkRowsSource(
            ObserveDebtSummaryUseCase(FakeDebtRepository()),
            FakePurchaseGoalRepository(),
            ObserveCaptureSummaryUseCase(FakeNotificationCaptureRepository()),
        ),
    )

    @Test
    fun `a failed preference write is reported without its cause`() = runTest {
        val viewModel = buildViewModel()

        viewModel.onIntent(SettingsIntent.OnReplayOnboarding)

        assertEquals(SettingsEffect.PreferenceSaveFailed, viewModel.effect.first())
    }
}
