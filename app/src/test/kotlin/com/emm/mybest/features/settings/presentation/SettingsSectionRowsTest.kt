package com.emm.mybest.features.settings.presentation

import app.cash.turbine.test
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
import com.emm.mybest.features.settings.presentation.goals.GoalField
import com.emm.mybest.features.settings.presentation.goals.GoalRowState
import com.emm.mybest.features.settings.presentation.links.LinkRowsSource
import com.emm.mybest.features.settings.presentation.onboarding.SetupSection
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeNotificationCaptureRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsSectionRowsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun buildViewModel(): SettingsViewModel {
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
                restoreDatabaseBackupUseCase = mockk<RestoreDatabaseBackupUseCase>(),
                appRestarter = mockk<AppRestarter>(relaxUnitFun = true),
            ),
            userPreferencesRepository = mockk<UserPreferencesRepository>(),
            linkRowsSource = LinkRowsSource(
                ObserveDebtSummaryUseCase(FakeDebtRepository()),
                FakePurchaseGoalRepository(),
                ObserveCaptureSummaryUseCase(FakeNotificationCaptureRepository()),
            ),
        )
    }

    @Test
    fun `each setup section gets exactly its own rows in order`() = runTest {
        val viewModel = buildViewModel()

        viewModel.state.test {
            val sectionRows = expectMostRecentItem().sectionRows
            assertEquals(
                listOf(
                    GoalField.WEEKLY_GYM,
                    GoalField.WEEKLY_DIET,
                    GoalField.WEEKLY_ENGLISH,
                    GoalField.WEEKLY_ALCOHOL,
                ),
                sectionRows.getValue(SetupSection.CHECKS).map { it.field },
            )
            assertEquals(
                listOf(GoalField.MONTHLY_OUTING_LIMIT, GoalField.TYPICAL_OUTING_COST),
                sectionRows.getValue(SetupSection.OUTINGS).map { it.field },
            )
            assertEquals(emptyList<GoalRowState>(), sectionRows.getValue(SetupSection.MONEY))
            assertEquals(
                listOf(GoalField.TARGET_WEIGHT),
                sectionRows.getValue(SetupSection.WEIGHT).map { it.field },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }
}
