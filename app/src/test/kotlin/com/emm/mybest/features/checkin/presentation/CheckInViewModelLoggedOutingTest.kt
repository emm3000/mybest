package com.emm.mybest.features.checkin.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

private val OLDER_PLANNED = Outing(2, THURSDAY, OutingKind.PLANNED, LIMITS, checkIn = null)
private val UNPLANNED = Outing(1, FRIDAY, OutingKind.UNPLANNED, limits = null, checkIn = null)
private val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = SATURDAY_MORNING - 8.hours)
private val TAXI = OutingExpense(Money(12_50), isDrink = false, loggedAt = SATURDAY_MORNING - 7.hours)

class CheckInViewModelLoggedOutingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val expenses = FakeOutingExpenseRepository(mapOf(PLANNED.id to listOf(DRINK, DRINK, TAXI)))

    @Test
    fun `the form opens with the sum of the expenses and the count of drinks`() = runTest {
        val state = stateOf(checkInViewModel(FakeOutingRepository(listOf(PLANNED)), expenses))

        assertEquals("62.50", state.form.spentInput)
        assertEquals("2", state.form.drinksInput)
    }

    @Test
    fun `with no expenses logged the form opens empty, not at zero`() = runTest {
        val state = stateOf(checkInViewModel(FakeOutingRepository(listOf(PLANNED))))

        assertEquals(CheckInForm(), state.form)
    }

    @Test
    fun `the return time is asked even when the rest is filled in`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(PLANNED)), expenses)

        val opened = stateOf(viewModel)
        val answered = act(viewModel, CheckInIntent.OnReturnTimeSelected(1, 40))

        assertNull(opened.returnTimeLabel)
        assertFalse(opened.canSave)
        assertTrue(answered.canSave)
    }

    @Test
    fun `both values can be edited and what is saved is what the form shows`() = runTest {
        val repository = FakeOutingRepository(listOf(PLANNED))
        val viewModel = checkInViewModel(repository, expenses)
        stateOf(viewModel)

        val shown = act(viewModel, CheckInIntent.OnSpentChange("80"), CheckInIntent.OnReturnTimeSelected(1, 40))
        act(viewModel, CheckInIntent.OnDrinksChange("3"), CheckInIntent.OnSaveClick)

        assertEquals("80" to "2", shown.form.spentInput to shown.form.drinksInput)
        assertEquals(
            CheckIn(Money(80_00), drinks = 3, LocalTime(1, 40), mood = null),
            repository.observeAll().first().single().checkIn,
        )
    }

    @Test
    fun `an edit is kept when the expenses are emitted again`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(PLANNED)), expenses)
        stateOf(viewModel)
        act(viewModel, CheckInIntent.OnSpentChange(""), CheckInIntent.OnDrinksChange("3"))

        expenses.add(PLANNED.id, DRINK)
        advanceUntilIdle()

        assertEquals("" to "3", viewModel.state.value.form.let { it.spentInput to it.drinksInput })
    }

    @Test
    fun `saving the filled form records the alcohol check`() = runTest {
        val dailyChecks = FakeDailyCheckRepository()
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(PLANNED), dailyChecks = dailyChecks), expenses)
        stateOf(viewModel)

        act(viewModel, CheckInIntent.OnReturnTimeSelected(1, 40), CheckInIntent.OnSaveClick)

        assertEquals(
            listOf(DailyCheckType.ALCOHOL to true),
            dailyChecks.observeRange(FRIDAY, FRIDAY).first().map { it.type to it.isDone },
        )
    }

    @Test
    fun `an edit made for one outing does not reach the form of the next`() = runTest {
        val repository = FakeOutingRepository(listOf(OLDER_PLANNED, PLANNED))
        val viewModel = checkInViewModel(repository, expenses)
        stateOf(viewModel)
        act(viewModel, CheckInIntent.OnSpentChange("80"))

        repository.saveCheckIn(OLDER_PLANNED.id, CheckIn(Money(80_00), drinks = 0, LocalTime(1, 0), mood = null))
        advanceUntilIdle()

        assertEquals("62.50", viewModel.state.value.form.spentInput)
    }

    @Test
    fun `an edit right after save does not reach the form of the next outing`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(OLDER_PLANNED, PLANNED)), expenses)
        val screen = observe(viewModel)
        act(
            viewModel,
            CheckInIntent.OnSpentChange("80"),
            CheckInIntent.OnDrinksChange("0"),
            CheckInIntent.OnReturnTimeSelected(1, 0),
            CheckInIntent.OnSaveClick,
            CheckInIntent.OnSpentChange("800"),
        )
        act(viewModel, CheckInIntent.OnDoneClick)
        leave(screen)

        val seen = observeFromStart(viewModel)

        assertEquals("62.50", seen.last().form.spentInput)
    }

    @Test
    fun `the form says the wristband was left on only when the outing was the evening before`() = runTest {
        val lastNight = stateOf(checkInViewModel(FakeOutingRepository(listOf(PLANNED))))
        val older = stateOf(checkInViewModel(FakeOutingRepository(listOf(OLDER_PLANNED))))

        assertTrue(lastNight.isWristbandOnSinceLastNight)
        assertFalse(older.isWristbandOnSinceLastNight)
    }

    @Test
    fun `an unplanned outing had no wristband to leave on`() = runTest {
        val state = stateOf(checkInViewModel(FakeOutingRepository(listOf(UNPLANNED))))

        assertFalse(state.isWristbandOnSinceLastNight)
    }

    @Test
    fun `a form left open until the next day keeps its edits and stops talking about last night`() = runTest {
        val clock = MutableClock(SATURDAY_MORNING)
        val appDayClock = AppDayClock(clock, LIMA)
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(PLANNED)), expenses, appDayClock)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        viewModel.onIntent(CheckInIntent.OnSpentChange("80"))

        clock.instant = SATURDAY_MORNING + 1.days
        appDayClock.noticeReturn()
        runCurrent()

        assertFalse(viewModel.state.value.isWristbandOnSinceLastNight)
        assertEquals("80", viewModel.state.value.form.spentInput)
    }
}
