package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.ProgressPhoto
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.models.WeightEntry
import com.emm.mybest.domain.repository.DailyCheckRepository
import com.emm.mybest.domain.usecase.checkin.ObserveCheckInTaskUseCase
import com.emm.mybest.domain.usecase.checkin.ObserveHasPendingCheckInUseCase
import com.emm.mybest.domain.usecase.dailycheck.ObserveCheckWeeksUseCase
import com.emm.mybest.domain.usecase.dailycheck.ToggleDailyCheckUseCase
import com.emm.mybest.domain.usecase.goal.ObserveGoalProgressUseCase
import com.emm.mybest.domain.usecase.home.ObservePastEveningsUseCase
import com.emm.mybest.domain.usecase.home.ResolveHomeDestinationUseCase
import com.emm.mybest.domain.usecase.preouting.GetEstimatedOutingCostUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveInstallmentInputsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveNearestInstallmentUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveTonightUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveRelapsesUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsUseCases
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf

internal data class HomeUseCasesFixture(
    val weights: List<WeightEntry> = emptyList(),
    val photos: List<ProgressPhoto> = emptyList(),
    val dailyChecks: DailyCheckRepository = FakeDailyCheckRepository(),
    val outings: FakeOutingRepository = FakeOutingRepository(),
    val debts: FakeDebtRepository = FakeDebtRepository(),
    val goals: FakePurchaseGoalRepository = FakePurchaseGoalRepository(),
    val setup: Setup = Setup(),
) {
    private val setupRepository = FakeSetupRepository(setup)

    fun build(appDayClock: AppDayClock): HomeUseCases = HomeUseCases(
        observeWeightProgress = mockk { every { this@mockk() } returns flowOf(weights) },
        observePhotos = mockk { every { this@mockk() } returns flowOf(photos) },
        observeCheckWeeks = ObserveCheckWeeksUseCase(dailyChecks, setupRepository, outings),
        toggleDailyCheck = ToggleDailyCheckUseCase(dailyChecks, outings),
        resolveDestination = ResolveHomeDestinationUseCase(
            ObserveCheckInTaskUseCase(outings, FakeOutingExpenseRepository(), appDayClock),
            ObserveTonightUseCase(outings, appDayClock),
            appDayClock,
        ),
        pastOutings = PastOutingsUseCases(
            observePastEvenings = ObservePastEveningsUseCase(outings, setupRepository),
            observeGoalProgress = ObserveGoalProgressUseCase(goals),
            observeTonight = ObserveTonightUseCase(outings, appDayClock),
            observeCheckInTask = ObserveCheckInTaskUseCase(outings, FakeOutingExpenseRepository(), appDayClock),
            observeReturnTimes = ObserveReturnTimesUseCase(
                ObserveRelapsesUseCase(outings, setupRepository),
                dailyChecks,
                appDayClock,
            ),
        ),
        observeHasPendingCheckIn = ObserveHasPendingCheckInUseCase(outings, appDayClock),
        observeNextInstallment = ObserveNearestInstallmentUseCase(
            ObserveInstallmentInputsUseCase(debts, appDayClock),
            GetEstimatedOutingCostUseCase(setupRepository, outings),
        ),
    )
}
