package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PreOutingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val gatedOutings = GatedOutingRepository(outings)

    @Test
    fun `the ticket waits until the last limits are loaded`() = runTest {
        outings.recordPlanned(THURSDAY, LAST_LIMITS)
        val loadGate = CompletableDeferred<Unit>()
        gatedOutings.loadGate = loadGate
        val viewModel = open(preOutingViewModel(gatedOutings))
        val beforeLoading = decisionOf(viewModel)

        loadGate.complete(Unit)

        assertEquals(PreOutingDecisionState.Loading, beforeLoading)
        assertEquals(LAST_LIMITS, undecided(viewModel)?.limits)
    }

    @Test
    fun `an undecided day shows the limits with their labels and the next outing number`() = runTest {
        outings.recordPlanned(THURSDAY, LAST_LIMITS)

        val expected = PreOutingDecisionState.Undecided(
            appDay = FRIDAY,
            outingNumber = 2,
            limits = LAST_LIMITS,
            moneyLabel = "S/ 250",
            returnTimeLabel = "1:30",
            contextLine = ContextLine.GoalPrompt,
            canStayIn = true,
        )
        assertEquals(expected, decisionOf(open(preOutingViewModel(gatedOutings))))
    }

    @Test
    fun `the context line follows the money on the dial`() = runTest {
        val scenario = Scenario(goal = PurchaseGoal("Zapatillas", Money(480_00)))
        val viewModel = open(preOutingViewModel(gatedOutings, scenario))
        assertEquals(ContextLine.GoalShare("Zapatillas", percent = 25), undecided(viewModel)?.contextLine)

        send(viewModel, PreOutingIntent.OnMoneyChange(Money(240_00)))

        assertEquals(ContextLine.GoalShare("Zapatillas", percent = 50), undecided(viewModel)?.contextLine)
        assertEquals("S/ 240", undecided(viewModel)?.moneyLabel)
    }

    @Test
    fun `the prompt opens the purchase goal`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnGoalPromptClick)
            assertEquals(PreOutingEffect.OpenPurchaseGoal, awaitItem())
        }
    }

    @Test
    fun `a planned day shows its outing with the color of its id`() = runTest {
        outings.recordPlanned(THURSDAY, LAST_LIMITS)
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)

        val planned = PreOutingDecisionState.PlannedLimits("S/ 120", drinks = 3, returnTimeLabel = "2:00")
        assertEquals(
            PreOutingDecisionState.WentOut(outingNumber = 2, limits = planned),
            decisionOf(open(preOutingViewModel(gatedOutings))),
        )
    }

    @Test
    fun `a won night shows its estimate with the color of the next outing`() = runTest {
        outings.recordPlanned(THURSDAY, LAST_LIMITS)
        outings.recordWonNight(WonNight(FRIDAY, Money(99_50)))

        assertEquals(
            PreOutingDecisionState.StayedIn(nextOutingNumber = 2, estimateLabel = "S/ 99.50"),
            decisionOf(open(preOutingViewModel(gatedOutings))),
        )
    }
}
