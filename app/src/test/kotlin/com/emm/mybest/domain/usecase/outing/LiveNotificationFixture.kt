package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.testing.FakeLiveOutingNotifier
import com.emm.mybest.testing.FakeNotificationDismissals
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeOutingTransaction
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.time.Clock

internal class LiveNotificationFixture(
    storedOutings: List<Outing> = listOf(LIVE),
    logged: List<OutingExpense> = emptyList(),
) {
    val outings = FakeOutingRepository(storedOutings)
    val expenses = FakeOutingExpenseRepository(mapOf(LIVE.id to logged))
    val dismissals = FakeNotificationDismissals()
    val notifier = FakeLiveOutingNotifier()

    fun startProcess(
        clock: Clock = FixedClock(SATURDAY_AT_02_00),
        writes: OutingExpenseRepository = expenses,
    ) = LiveNotificationProcess(this, AppDayClock(clock, LIMA), writes)
}

internal class LiveNotificationProcess(
    fixture: LiveNotificationFixture,
    clock: AppDayClock,
    writes: OutingExpenseRepository,
) {
    private val observeLiveOuting = ObserveLiveOutingUseCase(fixture.outings, fixture.expenses, clock)
    private val logExpense = LogOutingExpenseUseCase(fixture.outings, writes, FakeOutingTransaction(), clock)
    private val update = UpdateLiveNotificationUseCase(observeLiveOuting, fixture.dismissals, fixture.notifier)
    private val sync = SyncLiveNotificationUseCase(observeLiveOuting, update)

    val logDrink = LogDrinkFromNotificationUseCase(observeLiveOuting, logExpense, update)
    val dismiss = DismissLiveNotificationUseCase(observeLiveOuting, fixture.dismissals, update)

    fun syncIn(scope: TestScope) {
        scope.backgroundScope.launch { sync() }
        scope.runCurrent()
    }
}
