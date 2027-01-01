package com.emm.mybest.features.preouting.presentation

import androidx.lifecycle.SavedStateHandle
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.usecase.outing.CutWristbandUseCase
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.ObserveLiveOutingUseCase
import com.emm.mybest.domain.usecase.outing.ObserveMinutesToReturnUseCase
import com.emm.mybest.domain.usecase.outing.UndoLastOutingExpenseUseCase
import com.emm.mybest.domain.usecase.preouting.GetEstimatedOutingCostUseCase
import com.emm.mybest.domain.usecase.preouting.HasDecisionOnUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveContextInputsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveInstallmentInputsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveOutingMonthUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveTonightUseCase
import com.emm.mybest.domain.usecase.preouting.PlanOutingUseCase
import com.emm.mybest.domain.usecase.preouting.PreOutingDecisionUseCases
import com.emm.mybest.domain.usecase.preouting.RecordWonNightUseCase
import com.emm.mybest.features.preouting.presentation.cut.CutAndRequestResult
import com.emm.mybest.features.preouting.presentation.cut.OutingResultRequest
import com.emm.mybest.features.preouting.presentation.live.CurrentPrompt
import com.emm.mybest.features.preouting.presentation.live.LiveOutingLog
import com.emm.mybest.features.preouting.presentation.live.LiveOutingState
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingTransaction
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlin.time.TimeSource

internal val LIMA = TimeZone.of("America/Lima")
internal val FRIDAY = LocalDate(2026, 10, 23)
internal val SATURDAY = LocalDate(2026, 10, 24)
internal val THURSDAY = LocalDate(2026, 10, 22)
internal val FIRST_TIME_LIMITS = Limits(Money(120_00), drinks = 3, returnTime = LocalTime(2, 0))
internal val LAST_LIMITS = Limits(Money(250_00), drinks = 5, returnTime = LocalTime(1, 30))

internal class GatedOutingRepository(
    private val delegate: OutingRepository,
) : OutingRepository by delegate {

    var loadGate: CompletableDeferred<Unit>? = null
    var gate: CompletableDeferred<Unit>? = null
    var failure: Throwable? = null
    var recordPlannedCalls = 0
    var wonNightGate: CompletableDeferred<Unit>? = null
    var wonNightFailure: Throwable? = null
    var recordWonNightCalls = 0
    var checkInGate: CompletableDeferred<Unit>? = null
    var checkInFailure: Throwable? = null

    override fun observeAll(): Flow<List<Outing>> = flow {
        loadGate?.await()
        emitAll(delegate.observeAll())
    }

    override suspend fun recordPlanned(appDay: LocalDate, limits: Limits): Long {
        recordPlannedCalls++
        failure?.let { throw it }
        gate?.await()
        return delegate.recordPlanned(appDay, limits)
    }

    override suspend fun saveCheckIn(outingId: Long, checkIn: CheckIn) {
        checkInFailure?.let { throw it }
        checkInGate?.await()
        delegate.saveCheckIn(outingId, checkIn)
    }

    override suspend fun saveCheckInRecordingDrinking(outingId: Long, checkIn: CheckIn) {
        checkInFailure?.let { throw it }
        checkInGate?.await()
        delegate.saveCheckInRecordingDrinking(outingId, checkIn)
    }

    override suspend fun recordWonNight(wonNight: WonNight) {
        recordWonNightCalls++
        wonNightFailure?.let { throw it }
        wonNightGate?.await()
        delegate.recordWonNight(wonNight)
    }
}

internal class SlowOutingExpenseRepository(
    private val delegate: OutingExpenseRepository,
) : OutingExpenseRepository by delegate {

    var failure: Throwable? = null
    var writeTime = 50.milliseconds

    override suspend fun add(outingId: Long, expense: OutingExpense) {
        delay(writeTime)
        failure?.let { throw it }
        delegate.add(outingId, expense)
    }

    override suspend fun deleteLastAdded(outingId: Long) {
        delay(writeTime)
        failure?.let { throw it }
        delegate.deleteLastAdded(outingId)
    }
}

internal data class Scenario(
    val today: LocalDate = FRIDAY,
    val setup: Setup = Setup(typicalOutingCost = Money(380_00)),
    val goal: PurchaseGoal? = null,
)

internal fun eveningOf(appDay: LocalDate): Instant = LocalDateTime(appDay, LocalTime(21, 0)).toInstant(LIMA)

internal fun preOutingViewModel(
    outings: OutingRepository,
    scenario: Scenario = Scenario(),
    expenses: OutingExpenseRepository = FakeOutingExpenseRepository(),
    clock: AppDayClock = AppDayClock(FixedClock(eveningOf(scenario.today)), LIMA),
    timeSource: TimeSource = TestTimeSource(),
    resultRequest: OutingResultRequest = OutingResultRequest(),
    savedState: SavedStateHandle = SavedStateHandle(),
): PreOutingViewModel {
    val setup = FakeSetupRepository(scenario.setup)
    val transaction = FakeOutingTransaction()
    val hasDecisionOn = HasDecisionOnUseCase(outings)
    return PreOutingViewModel(
        observeContextInputs = ObserveContextInputsUseCase(
            ObserveOutingMonthUseCase(outings, setup, clock),
            FakePurchaseGoalRepository(scenario.goal),
            ObserveInstallmentInputsUseCase(FakeDebtRepository(), clock),
        ),
        decisions = PreOutingDecisionUseCases(
            observeTonight = ObserveTonightUseCase(outings, clock),
            planOuting = PlanOutingUseCase(outings, hasDecisionOn, clock),
            recordWonNight = RecordWonNightUseCase(
                outings,
                hasDecisionOn,
                GetEstimatedOutingCostUseCase(setup, outings),
                clock,
            ),
        ),
        liveOutingLog = LiveOutingLog(
            ObserveLiveOutingUseCase(outings, expenses, clock),
            ObserveMinutesToReturnUseCase(clock),
            LogOutingExpenseUseCase(outings, expenses, transaction, clock),
            UndoLastOutingExpenseUseCase(outings, expenses, clock),
            CutAndRequestResult(CutWristbandUseCase(outings, expenses, transaction, clock), resultRequest),
            CurrentPrompt(timeSource),
        ),
        resultRequest = resultRequest,
        chosenLimits = ChosenLimits(savedState),
    )
}

internal fun SavedStateHandle.afterProcessDeath() = SavedStateHandle(keys().associateWith { key -> get<Any>(key) })

internal fun TestScope.open(viewModel: PreOutingViewModel): PreOutingViewModel {
    backgroundScope.launch { viewModel.state.collect {} }
    advanceUntilIdle()
    return viewModel
}

internal fun TestScope.decisionOf(viewModel: PreOutingViewModel): PreOutingDecisionState {
    advanceUntilIdle()
    return viewModel.state.value.decision
}

internal fun TestScope.undecided(viewModel: PreOutingViewModel): PreOutingDecisionState.Undecided? =
    decisionOf(viewModel) as? PreOutingDecisionState.Undecided

internal fun TestScope.liveOuting(viewModel: PreOutingViewModel): LiveOutingState {
    advanceUntilIdle()
    return liveOutingNow(viewModel)
}

internal fun liveOutingNow(viewModel: PreOutingViewModel): LiveOutingState =
    (viewModel.state.value.decision as PreOutingDecisionState.Live).outing

internal fun TestScope.send(viewModel: PreOutingViewModel, intent: PreOutingIntent) {
    viewModel.onIntent(intent)
    advanceUntilIdle()
}

internal fun TestScope.chooseLimits(viewModel: PreOutingViewModel) {
    send(viewModel, PreOutingIntent.OnMoneyChange(Money(150_00)))
    send(viewModel, PreOutingIntent.OnDrinksStep(1))
    send(viewModel, PreOutingIntent.OnReturnTimeStep(-1))
}

internal val CHOSEN_LIMITS = Limits(Money(150_00), drinks = 4, returnTime = LocalTime(1, 30))
