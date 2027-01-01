package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeOutingTransaction
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LogExpenseDuringCutTest {

    private val clock = AppDayClock(FixedClock(SATURDAY_AT_02_00), LIMA)
    private val outings = HeldOutingRepository(FakeOutingRepository(initialOutings = listOf(LIVE)))
    private val stored = FakeOutingExpenseRepository(mapOf(LIVE.id to listOf(DRINK)))
    private val expenses = HeldOutingExpenseRepository(stored)
    private val transaction = FakeOutingTransaction()
    private val logExpense = LogOutingExpenseUseCase(outings, expenses, transaction, clock)
    private val cutWristband = CutWristbandUseCase(outings, expenses, transaction, clock)

    private suspend fun drinksInCheckIn(): Int? = outings.observeAll().first().single().checkIn?.drinks

    @Test
    fun `a drink logged while the cut is being saved is refused`() = runTest {
        outings.hold = CompletableDeferred()
        val cut = async { cutWristband() }
        runCurrent()

        val logged = async { logExpense(DRINK.amount, isDrink = true) }
        runCurrent()
        outings.hold?.complete(Unit)

        assertEquals(CutWristbandResult.Cut(LIVE.id), cut.await())
        assertEquals(LogOutingExpenseResult.NoLiveOuting, logged.await())
        assertEquals(1 to 1, stored.stored.getValue(LIVE.id).size to drinksInCheckIn())
    }

    @Test
    fun `a cut made while a drink is being logged counts that drink`() = runTest {
        expenses.hold = CompletableDeferred()
        val logged = async { logExpense(DRINK.amount, isDrink = true) }
        runCurrent()

        val cut = async { cutWristband() }
        runCurrent()
        expenses.hold?.complete(Unit)

        assertEquals(LogOutingExpenseResult.Logged, logged.await())
        assertEquals(CutWristbandResult.Cut(LIVE.id), cut.await())
        assertEquals(2 to 2, stored.stored.getValue(LIVE.id).size to drinksInCheckIn())
    }
}

private class HeldOutingRepository(private val delegate: OutingRepository) : OutingRepository by delegate {

    var hold: CompletableDeferred<Unit>? = null

    override suspend fun saveCheckInRecordingDrinking(outingId: Long, checkIn: CheckIn) {
        hold?.await()
        delegate.saveCheckInRecordingDrinking(outingId, checkIn)
    }
}

private class HeldOutingExpenseRepository(
    private val delegate: OutingExpenseRepository,
) : OutingExpenseRepository by delegate {

    var hold: CompletableDeferred<Unit>? = null

    override suspend fun add(outingId: Long, expense: OutingExpense) {
        hold?.await()
        delegate.add(outingId, expense)
    }
}
