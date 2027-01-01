package com.emm.mybest.features.checkin.presentation

import app.cash.turbine.test
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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

private val OLDER_UNPLANNED = Outing(2, THURSDAY, OutingKind.UNPLANNED, limits = null, checkIn = null)
private val UNPLANNED = Outing(1, FRIDAY, OutingKind.UNPLANNED, limits = null, checkIn = null)

private val CHECK_IN = CheckIn(Money(150_00), drinks = 2, returnTime = LocalTime(1, 0), mood = null)

private class SlowToSaveOutingRepository(private val delegate: OutingRepository) : OutingRepository by delegate {

    override suspend fun saveCheckIn(outingId: Long, checkIn: CheckIn) {
        delay(100)
        delegate.saveCheckIn(outingId, checkIn)
    }

    override suspend fun saveCheckInRecordingDrinking(outingId: Long, checkIn: CheckIn) {
        delay(100)
        delegate.saveCheckInRecordingDrinking(outingId, checkIn)
    }
}

private class CountingOutingRepository(private val delegate: OutingRepository) : OutingRepository by delegate {

    var saveCheckInCalls = 0
        private set

    override suspend fun saveCheckIn(outingId: Long, checkIn: CheckIn) {
        saveCheckInCalls++
        delegate.saveCheckIn(outingId, checkIn)
    }

    override suspend fun saveCheckInRecordingDrinking(outingId: Long, checkIn: CheckIn) {
        saveCheckInCalls++
        delegate.saveCheckInRecordingDrinking(outingId, checkIn)
    }
}

class CheckInViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val answerUnplanned = arrayOf(CheckInIntent.OnSpentChange("90"), CheckInIntent.OnMoodSelect(3))

    private val answerPlanned = arrayOf(
        CheckInIntent.OnSpentChange("260"),
        CheckInIntent.OnDrinksChange("5"),
        CheckInIntent.OnReturnTimeSelected(1, 40),
        CheckInIntent.OnMoodSelect(2),
    )

    @Test
    fun `a pending planned outing opens the form with its day and limits`() = runTest {
        val state = stateOf(checkInViewModel(FakeOutingRepository(initialOutings = listOf(PLANNED))))

        assertTrue(state.isLoaded)
        assertEquals(CheckInStep.FORM, state.step)
        assertEquals("VIE · 23 OCT", state.dayLabel)
        assertEquals(CheckInLimitsState("S/ 200.00", "4", "02:00"), state.limits)
    }

    @Test
    fun `save is enabled once spend, drinks and return time are set, without a mood`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(initialOutings = listOf(PLANNED)))
        stateOf(viewModel)

        val partial = act(viewModel, *answerPlanned.copyOfRange(0, 2))
        assertFalse(partial.canSave)

        val complete = act(viewModel, answerPlanned[2])
        assertTrue(complete.canSave)
        assertEquals("01:40", complete.returnTimeLabel)
    }

    @Test
    fun `an unplanned outing needs only the spend`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(initialOutings = listOf(UNPLANNED)))
        stateOf(viewModel)

        val state = act(viewModel, CheckInIntent.OnSpentChange("90"))

        assertNull(state.limits)
        assertTrue(state.canSave)
    }

    @Test
    fun `saving stores the check-in and opens the result of the outing`() = runTest {
        val repository = FakeOutingRepository(initialOutings = listOf(PLANNED))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        act(viewModel, *answerPlanned, CheckInIntent.OnSaveClick)

        assertEquals(listOf(PLANNED.id), openedResults(viewModel))

        assertEquals(
            CheckIn(Money(260_00), 5, LocalTime(1, 40), mood = 2),
            repository.observeAll().first().single().checkIn,
        )
    }

    @Test
    fun `a result saved while no screen listens waits for the next one, which takes it once`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(initialOutings = listOf(PLANNED)))
        stateOf(viewModel)

        act(viewModel, *answerPlanned, CheckInIntent.OnSaveClick)

        assertEquals(listOf(PLANNED.id), openedResults(viewModel))
        assertEquals(emptyList<Long>(), openedResults(viewModel))
    }

    @Test
    fun `a form closed before its save ends never opens that result`() = runTest {
        val viewModel = checkInViewModel(SlowToSaveOutingRepository(FakeOutingRepository(listOf(PLANNED))))
        stateOf(viewModel)
        act(viewModel, *answerPlanned)

        viewModel.onIntent(CheckInIntent.OnSaveClick)
        runCurrent()
        viewModel.onIntent(CheckInIntent.OnFormClosed)
        advanceUntilIdle()

        assertEquals(emptyList<Long>(), openedResults(viewModel))
    }

    @Test
    fun `after a form closed during its save, the next check-in opens its own result`() = runTest {
        val outings = SlowToSaveOutingRepository(FakeOutingRepository(listOf(OLDER_UNPLANNED, PLANNED)))
        val viewModel = checkInViewModel(outings)
        stateOf(viewModel)
        act(viewModel, *answerUnplanned)
        viewModel.onIntent(CheckInIntent.OnSaveClick)
        runCurrent()
        viewModel.onIntent(CheckInIntent.OnFormClosed)
        advanceUntilIdle()

        act(viewModel, *answerPlanned, CheckInIntent.OnSaveClick)

        assertEquals(listOf(PLANNED.id), openedResults(viewModel))
    }

    @Test
    fun `save does nothing while an input is missing`() = runTest {
        val repository = FakeOutingRepository(initialOutings = listOf(PLANNED))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        val state = act(viewModel, CheckInIntent.OnSpentChange("260"), CheckInIntent.OnSaveClick)

        assertEquals(CheckInStep.FORM, state.step)
        assertTrue(repository.observeAll().first().single().isPendingCheckIn)
    }

    @Test
    fun `a return in the morning after counts as exceeding the return time`() = runTest {
        val repository = FakeOutingRepository(initialOutings = listOf(PLANNED))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        act(
            viewModel,
            CheckInIntent.OnSpentChange("150"),
            CheckInIntent.OnDrinksChange("4"),
            CheckInIntent.OnReturnTimeSelected(8, 30),
            CheckInIntent.OnMoodSelect(2),
            CheckInIntent.OnSaveClick,
        )

        val exceeded = repository.observeAll().first().single().limitResults().filter { it.exceededBy > 0 }
        assertEquals(listOf(LimitKind.RETURN_TIME), exceeded.map { it.kind })
    }

    @Test
    fun `done with nothing pending closes the screen`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(listOf(PLANNED.copy(checkIn = CHECK_IN))))
        assertEquals(CheckInStep.NO_TASK, stateOf(viewModel).step)

        viewModel.effect.test {
            viewModel.onIntent(CheckInIntent.OnDoneClick)
            assertEquals(CheckInEffect.Close, awaitItem())
        }
    }

    @Test
    fun `saving the oldest pending outing opens its result and leaves the form of the next one`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository(initialOutings = listOf(OLDER_UNPLANNED, PLANNED)))
        stateOf(viewModel)

        val next = act(viewModel, *answerUnplanned, CheckInIntent.OnSaveClick)

        assertEquals(listOf(OLDER_UNPLANNED.id), openedResults(viewModel))
        assertEquals("VIE · 23 OCT" to CheckInForm(), next.dayLabel to next.form)
    }

    @Test
    fun `saving twice in a row saves once and opens one result`() = runTest {
        val repository = CountingOutingRepository(FakeOutingRepository(initialOutings = listOf(PLANNED)))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)
        act(viewModel, *answerPlanned)

        viewModel.onIntent(CheckInIntent.OnSaveClick)
        viewModel.onIntent(CheckInIntent.OnSaveClick)

        assertEquals(listOf(PLANNED.id), openedResults(viewModel))
        assertEquals(1, repository.saveCheckInCalls)
    }

    @Test
    fun `not now closes the screen and leaves the outing pending`() = runTest {
        val repository = FakeOutingRepository(initialOutings = listOf(PLANNED))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        viewModel.effect.test {
            viewModel.onIntent(CheckInIntent.OnNotNowClick)
            assertEquals(CheckInEffect.Close, awaitItem())
        }

        assertEquals(listOf(PLANNED), repository.observeAll().first())
    }

    @Test
    fun `a weekend morning with no outing asks if the user went out`() = runTest {
        val state = stateOf(checkInViewModel(FakeOutingRepository()))

        assertEquals(CheckInStep.QUESTION, state.step)
        assertEquals("VIE · 23 OCT", state.dayLabel)
    }

    @Test
    fun `yes replaces the won night with an unplanned outing and opens its form`() = runTest {
        val repository = FakeOutingRepository(initialWonNights = listOf(WonNight(FRIDAY, Money(380_00))))
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        val state = act(viewModel, CheckInIntent.OnWentOutYesClick)

        assertEquals(CheckInStep.FORM, state.step)
        assertEquals(OutingKind.UNPLANNED, repository.observeAll().first().single().kind)
        assertTrue(repository.observeWonNights(FRIDAY, FRIDAY).first().isEmpty())
    }

    @Test
    fun `no closes the screen and the question does not come back`() = runTest {
        val repository = FakeOutingRepository()
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        viewModel.effect.test {
            viewModel.onIntent(CheckInIntent.OnWentOutNoClick)
            assertEquals(CheckInEffect.Close, awaitItem())
        }

        advanceUntilIdle()
        assertEquals(CheckInStep.NO_TASK, viewModel.state.value.step)
        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun `tapping yes twice records one outing and shows no error`() = runTest {
        val repository = FakeOutingRepository()
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)

        viewModel.effect.test {
            viewModel.onIntent(CheckInIntent.OnWentOutYesClick)
            viewModel.onIntent(CheckInIntent.OnWentOutYesClick)
            advanceUntilIdle()
            expectNoEvents()
        }

        assertEquals(1, repository.observeAll().first().size)
    }

    @Test
    fun `tapping no twice closes the screen once`() = runTest {
        val viewModel = checkInViewModel(FakeOutingRepository())
        stateOf(viewModel)

        viewModel.effect.test {
            viewModel.onIntent(CheckInIntent.OnWentOutNoClick)
            viewModel.onIntent(CheckInIntent.OnWentOutNoClick)
            advanceUntilIdle()
            assertEquals(CheckInEffect.Close, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `saving works after the answer to the question finished`() = runTest {
        val repository = FakeOutingRepository()
        val viewModel = checkInViewModel(repository)
        stateOf(viewModel)
        act(viewModel, CheckInIntent.OnWentOutYesClick)

        assertTrue(act(viewModel, *answerUnplanned).canSave)
        act(viewModel, CheckInIntent.OnSaveClick)

        assertEquals(Money(90_00), repository.observeAll().first().single().checkIn?.totalSpent)
    }
}
