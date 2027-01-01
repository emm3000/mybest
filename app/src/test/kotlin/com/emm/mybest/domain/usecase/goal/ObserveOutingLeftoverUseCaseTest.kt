package com.emm.mybest.domain.usecase.goal

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.GoalContribution
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.outing.OutingLeftover
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val FRIDAY = LocalDate(2026, 11, 6)
private val SATURDAY = LocalDate(2026, 11, 7)
private val GOAL = PurchaseGoal("Bicicleta", Money(100_00))
private val CLOSED = Outing(
    id = 7,
    appDay = FRIDAY,
    kind = OutingKind.PLANNED,
    limits = Limits(money = Money(100_00), drinks = 3, returnTime = LocalTime(2, 0)),
    checkIn = CheckIn(totalSpent = Money(60_00), drinks = 2, returnTime = LocalTime(1, 30), mood = null),
)

class ObserveOutingLeftoverUseCaseTest {

    private val byHand = GoalContribution(1, FRIDAY, Money(50_00))
    private val fromTheOuting = GoalContribution(2, SATURDAY, Money(40_00), outingId = CLOSED.id)

    private suspend fun leftoverOf(
        outing: Outing,
        goal: PurchaseGoal? = GOAL,
        contributions: List<GoalContribution> = emptyList(),
    ): OutingLeftover {
        val goalRepository = FakePurchaseGoalRepository(goal, contributions)
        val observeLeftover = ObserveOutingLeftoverUseCase(
            FakeOutingRepository(listOf(outing)),
            ObserveGoalProgressUseCase(goalRepository),
        )
        return observeLeftover(outing.id).first()
    }

    private fun spending(spent: Money): Outing = CLOSED.copy(checkIn = CLOSED.checkIn?.copy(totalSpent = spent))

    @Test
    fun `with a goal and money left the leftover can be kept for the goal`() = runTest {
        val leftover = leftoverOf(CLOSED, contributions = listOf(byHand))

        assertEquals(OutingLeftover.Keepable(CLOSED, "Bicicleta"), leftover)
    }

    @Test
    fun `with money left and no goal it asks for one`() = runTest {
        assertEquals(OutingLeftover.WithoutGoal, leftoverOf(CLOSED, goal = null))
    }

    @Test
    fun `once kept it tells how far the goal is`() = runTest {
        val kept = leftoverOf(CLOSED, contributions = listOf(byHand, fromTheOuting)) as? OutingLeftover.Kept

        assertEquals(Money(90_00) to GOAL, kept?.progress?.contributed to kept?.progress?.goal)
    }

    @Test
    fun `a leftover that paid the goal still reads as kept`() = runTest {
        val kept = leftoverOf(CLOSED, goal = GOAL.copy(price = Money(40_00)), contributions = listOf(fromTheOuting))

        assertEquals(Money(40_00), (kept as? OutingLeftover.Kept)?.progress?.contributed)
    }

    @Test
    fun `a goal that is already paid is not offered the leftover`() = runTest {
        val leftover = leftoverOf(CLOSED, contributions = listOf(byHand.copy(amount = GOAL.price)))

        assertEquals(OutingLeftover.NotOffered, leftover)
    }

    @Test
    fun `with nothing left or over the limit there is nothing to keep, with and without a goal`() = runTest {
        val leftovers = listOf(Money(100_00), Money(130_00)).flatMap { spent ->
            listOf(leftoverOf(spending(spent)), leftoverOf(spending(spent), goal = null))
        }

        assertEquals(List(4) { OutingLeftover.NotOffered }, leftovers)
    }

    @Test
    fun `an unplanned outing has nothing to keep, with and without a goal`() = runTest {
        val unplanned = CLOSED.copy(
            kind = OutingKind.UNPLANNED,
            limits = null,
            checkIn = CheckIn(Money(60_00), drinks = null, returnTime = null, mood = null),
        )

        assertEquals(
            List(2) { OutingLeftover.NotOffered },
            listOf(leftoverOf(unplanned), leftoverOf(unplanned, goal = null)),
        )
    }
}
