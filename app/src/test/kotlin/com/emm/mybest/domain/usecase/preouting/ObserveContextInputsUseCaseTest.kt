package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.models.Debt
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

private val LIMA = TimeZone.of("America/Lima")
private val GOAL = PurchaseGoal("Zapatillas", Money(480_00))
private val BANK = Debt(1, "Banco", balance = Money(5_000_00), installment = Money(400_00), paymentDay = 28)

class ObserveContextInputsUseCaseTest {

    private suspend fun lineFor(
        money: Money,
        monthlyOutingLimit: Int? = null,
        outings: List<Outing> = emptyList(),
        goal: PurchaseGoal? = null,
        debts: List<Debt> = emptyList(),
    ): ContextLine {
        val now = LocalDateTime(LocalDate(2026, 10, 23), LocalTime(21, 0)).toInstant(LIMA)
        val clock = AppDayClock(FixedClock(now), LIMA)
        val setup = FakeSetupRepository(Setup(monthlyOutingLimit = monthlyOutingLimit))
        val observeContextInputs = ObserveContextInputsUseCase(
            ObserveOutingMonthUseCase(FakeOutingRepository(outings), setup, clock),
            FakePurchaseGoalRepository(goal),
            ObserveInstallmentInputsUseCase(FakeDebtRepository(debts), clock),
        )
        return observeContextInputs().first().lineFor(money)
    }

    private fun outing(id: Long, day: LocalDate) = Outing(id, day, OutingKind.UNPLANNED, limits = null, checkIn = null)

    @Test
    fun `an outing over the monthly limit comes before the goal and the installment`() = runTest {
        val outings = listOf(outing(1, LocalDate(2026, 10, 2)), outing(2, LocalDate(2026, 10, 9)))

        val line = lineFor(Money(120_00), monthlyOutingLimit = 2, outings = outings, goal = GOAL, debts = listOf(BANK))

        assertEquals(ContextLine.OverMonthlyLimit, line)
    }

    @Test
    fun `an outing that reaches the monthly limit does not go over it`() = runTest {
        val outings = listOf(outing(1, LocalDate(2026, 10, 2)))

        val line = lineFor(Money(120_00), monthlyOutingLimit = 2, outings = outings, goal = GOAL)

        assertEquals(ContextLine.GoalShare("Zapatillas", percent = 25), line)
    }

    @Test
    fun `outings of another month do not count toward the monthly limit`() = runTest {
        val outings = listOf(outing(1, LocalDate(2026, 9, 25)), outing(2, LocalDate(2026, 9, 26)))

        val line = lineFor(Money(120_00), monthlyOutingLimit = 2, outings = outings)

        assertEquals(ContextLine.GoalPrompt, line)
    }

    @Test
    fun `the share of the goal price comes before the installment`() = runTest {
        val line = lineFor(Money(120_00), goal = GOAL, debts = listOf(BANK))

        assertEquals(ContextLine.GoalShare("Zapatillas", percent = 25), line)
    }

    @Test
    fun `money at or above the goal price pays the goal`() = runTest {
        assertEquals(ContextLine.GoalPaid("Zapatillas"), lineFor(Money(480_00), goal = GOAL))
        assertEquals(ContextLine.GoalPaid("Zapatillas"), lineFor(Money(490_00), goal = GOAL))
    }

    @Test
    fun `a goal share never reads 0 or 100 percent`() = runTest {
        val car = PurchaseGoal("Auto", Money(40_000_00))
        val bike = PurchaseGoal("Bici", Money(2_001_00))

        assertEquals(ContextLine.GoalShare("Auto", percent = 1), lineFor(Money(10_00), goal = car))
        assertEquals(ContextLine.GoalShare("Bici", percent = 99), lineFor(Money(2_000_00), goal = bike))
    }

    @Test
    fun `without a goal it is the share of the nearest installment`() = runTest {
        val card = Debt(2, "Tarjeta", balance = Money(900_00), installment = Money(300_00), paymentDay = 25)

        val line = lineFor(Money(120_00), debts = listOf(BANK, card))

        assertEquals(ContextLine.InstallmentPart("Tarjeta", paymentDay = 25, percent = 40), line)
    }

    @Test
    fun `an installment share never reads 0 percent`() = runTest {
        val house = BANK.copy(name = "Casa", installment = Money(4_000_00))

        val line = lineFor(Money(10_00), debts = listOf(house))

        assertEquals(ContextLine.InstallmentPart("Casa", paymentDay = 28, percent = 1), line)
    }

    @Test
    fun `with no goal and no installment it asks for a goal`() = runTest {
        assertEquals(ContextLine.GoalPrompt, lineFor(Money(120_00)))
        assertEquals(ContextLine.GoalPrompt, lineFor(Money(120_00), debts = listOf(BANK.copy(balance = Money.ZERO))))
    }
}
