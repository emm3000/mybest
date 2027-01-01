package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Clock

class ObserveLiveOutingUseCaseTest {

    private fun useCase(
        outing: Outing = LIVE,
        logged: List<OutingExpense> = emptyList(),
        clock: Clock = FixedClock(SATURDAY_AT_02_00),
    ) = ObserveLiveOutingUseCase(
        FakeOutingRepository(initialOutings = listOf(outing)),
        FakeOutingExpenseRepository(mapOf(outing.id to logged)),
        AppDayClock(clock, LIMA),
    )

    private suspend fun liveOutingWith(vararg logged: OutingExpense): LiveOuting =
        checkNotNull(useCase(logged = logged.toList())().first())

    @Test
    fun `emits the live outing with its expenses in the order logged`() = runTest {
        assertEquals(LiveOuting(id = 7, LIMITS, listOf(TAXI, DRINK)), useCase(logged = listOf(TAXI, DRINK))().first())
    }

    @Test
    fun `emits none for an unplanned outing or one already checked in`() = runTest {
        assertNull(useCase(UNPLANNED)().first())
        assertNull(useCase(CHECKED_IN)().first())
    }

    @Test
    fun `emits none when the app day ends at 05_00`() = runTest {
        val observeLiveOuting = useCase(clock = VirtualTimeClock(SATURDAY_AT_02_00, this))

        val emitted = observeLiveOuting().take(2).toList()

        assertEquals(listOf(LiveOuting(id = 7, LIMITS, emptyList()), null), emitted)
    }

    @Test
    fun `money left is the limit minus every expense and goes below zero past it`() = runTest {
        assertEquals(Money(62_50), liveOutingWith(DRINK, TAXI).moneyLeft)
        assertEquals(Money(-5_00), liveOutingWith(DRINK, TAXI.copy(amount = Money(80_00))).moneyLeft)
    }

    @Test
    fun `drinks left is the limit minus the drinks and goes below zero past it`() = runTest {
        assertEquals(2, liveOutingWith(DRINK, TAXI).drinksLeft)
        assertEquals(-1, liveOutingWith(DRINK, DRINK, DRINK, DRINK).drinksLeft)
    }

    @Test
    fun `the drink price is the amount of the last drink`() = runTest {
        assertEquals(Money(30_00), liveOutingWith(DRINK, DRINK.copy(amount = Money(30_00)), TAXI).drinkPrice)
    }

    @Test
    fun `there is no drink price before the first drink`() = runTest {
        assertNull(liveOutingWith(TAXI).drinkPrice)
    }
}
