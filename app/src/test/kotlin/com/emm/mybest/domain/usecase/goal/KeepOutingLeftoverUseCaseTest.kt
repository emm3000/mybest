package com.emm.mybest.domain.usecase.goal

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.GoalContribution
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.testing.FakePurchaseGoalRepository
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
private val FRIDAY = LocalDate(2026, 11, 6)
private val SATURDAY = LocalDate(2026, 11, 7)
private val GOAL = PurchaseGoal("Bicicleta", Money(1_500_00))
private val CLOSED = Outing(
    id = 7,
    appDay = FRIDAY,
    kind = OutingKind.PLANNED,
    limits = Limits(money = Money(100_00), drinks = 3, returnTime = LocalTime(2, 0)),
    checkIn = CheckIn(totalSpent = Money(60_00), drinks = 2, returnTime = LocalTime(1, 30), mood = null),
)

class KeepOutingLeftoverUseCaseTest {

    private val repository = FakePurchaseGoalRepository(initialGoal = GOAL)

    private val keepLeftover = KeepOutingLeftoverUseCase(
        purchaseGoalRepository = repository,
        appDayClock = AppDayClock(FixedClock(LocalDateTime(2026, 11, 7, 10, 0).toInstant(LIMA)), LIMA),
    )

    @Test
    fun `keeping the leftover adds the money limit minus the spend on the current app day`() = runTest {
        val result = keepLeftover(CLOSED)

        assertEquals(listOf(GoalContribution(1, SATURDAY, Money(40_00), outingId = 7)), contributions())
        assertEquals(KeepOutingLeftoverResult.Kept, result)
    }

    @Test
    fun `refuses the leftover when there is no goal`() = runTest {
        repository.clearGoal()

        assertRefused(KeepOutingLeftoverResult.NoGoal, CLOSED)
    }

    @Test
    fun `refuses an outing that left nothing`() = runTest {
        assertRefused(KeepOutingLeftoverResult.NothingLeft, CLOSED.withSpend(Money(100_00)))
        assertRefused(KeepOutingLeftoverResult.NothingLeft, CLOSED.withSpend(Money(130_00)))
    }

    @Test
    fun `refuses the leftover of an outing that already gave it`() = runTest {
        keepLeftover(CLOSED)

        val result = keepLeftover(CLOSED)

        assertEquals(KeepOutingLeftoverResult.AlreadyKept, result)
        assertEquals(1, contributions().size)
    }

    @Test
    fun `refuses an unplanned outing`() = runTest {
        assertRefused(KeepOutingLeftoverResult.NothingLeft, CLOSED.copy(kind = OutingKind.UNPLANNED, limits = null))
    }

    @Test
    fun `refuses an outing that is not closed`() = runTest {
        assertRefused(KeepOutingLeftoverResult.NothingLeft, CLOSED.copy(checkIn = null))
    }

    @Test
    fun `deleting the contribution allows keeping the leftover again`() = runTest {
        keepLeftover(CLOSED)
        contributions().forEach { repository.deleteContribution(it.id) }

        val result = keepLeftover(CLOSED)

        assertEquals(listOf(Money(40_00)), contributions().map { it.amount })
        assertEquals(KeepOutingLeftoverResult.Kept, result)
    }

    private suspend fun assertRefused(refusal: KeepOutingLeftoverResult, outing: Outing) {
        val result = keepLeftover(outing)

        assertEquals(refusal, result)
        assertEquals(emptyList<GoalContribution>(), contributions())
    }

    private fun Outing.withSpend(spent: Money): Outing = copy(checkIn = checkIn?.copy(totalSpent = spent))

    private suspend fun contributions(): List<GoalContribution> = repository.observeContributions().first()
}
