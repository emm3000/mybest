package com.emm.mybest.features.checkin.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.usecase.checkin.ObserveCheckInTaskUseCase
import com.emm.mybest.domain.usecase.checkin.RecordNoOutingUseCase
import com.emm.mybest.domain.usecase.checkin.RecordUnplannedOutingUseCase
import com.emm.mybest.domain.usecase.checkin.SaveCheckInUseCase
import com.emm.mybest.domain.usecase.outing.ObserveOutingResultUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveRelapsesUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val LIMA = TimeZone.of("America/Lima")
internal val THURSDAY = LocalDate(2026, 10, 22)
internal val FRIDAY = LocalDate(2026, 10, 23)
internal val SATURDAY_MORNING = LocalDateTime(LocalDate(2026, 10, 24), LocalTime(9, 0)).toInstant(LIMA)
internal val LIMITS = Limits(Money(200_00), drinks = 4, returnTime = LocalTime(2, 0))
internal val PLANNED = Outing(1, FRIDAY, OutingKind.PLANNED, LIMITS, checkIn = null)

internal fun checkInViewModel(
    repository: OutingRepository,
    expenses: OutingExpenseRepository = FakeOutingExpenseRepository(),
    clock: AppDayClock = AppDayClock(FixedClock(SATURDAY_MORNING), LIMA),
): CheckInViewModel = CheckInViewModel(
    CheckInUseCases(
        observeTask = ObserveCheckInTaskUseCase(repository, expenses, clock),
        saveCheckIn = SaveCheckInUseCase(repository),
        recordUnplannedOuting = RecordUnplannedOutingUseCase(repository),
        recordNoOuting = RecordNoOutingUseCase(repository),
        observeResult = ObserveOutingResultUseCase(
            repository,
            expenses,
            ObserveReturnTimesUseCase(
                ObserveRelapsesUseCase(repository, FakeSetupRepository()),
                FakeDailyCheckRepository(),
                clock,
            ),
            clock,
        ),
    ),
)

internal fun TestScope.stateOf(viewModel: CheckInViewModel): CheckInState {
    observe(viewModel)
    return viewModel.state.value
}

internal fun TestScope.act(viewModel: CheckInViewModel, vararg intents: CheckInIntent): CheckInState {
    intents.forEach(viewModel::onIntent)
    advanceUntilIdle()
    return viewModel.state.value
}

internal fun TestScope.observe(viewModel: CheckInViewModel): Job {
    val screen = backgroundScope.launch { viewModel.state.collect {} }
    advanceUntilIdle()
    return screen
}

internal fun TestScope.observeFromStart(viewModel: CheckInViewModel): List<CheckInState> {
    val seen = mutableListOf<CheckInState>()
    backgroundScope.launch { viewModel.state.collect(seen::add) }
    runCurrent()
    advanceUntilIdle()
    return seen
}

internal suspend fun TestScope.leave(screen: Job) {
    screen.cancelAndJoin()
    advanceTimeBy(SUBSCRIPTION_TIMEOUT_MS + 1)
    runCurrent()
}
