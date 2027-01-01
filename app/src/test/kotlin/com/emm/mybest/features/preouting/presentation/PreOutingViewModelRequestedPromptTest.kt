package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.live.AskedAmount
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPrompt
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours

private const val OUTING_ID = 1L
private val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = eveningOf(FRIDAY))

class PreOutingViewModelRequestedPromptTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val stored = FakeOutingExpenseRepository()
    private val effects = mutableListOf<PreOutingEffect>()

    private suspend fun TestScope.openLiveOuting(): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        stored.add(OUTING_ID, DRINK)
        val expenses = SlowOutingExpenseRepository(stored)
        return open(preOutingViewModel(outings, expenses = expenses, timeSource = testTimeSource))
    }

    private fun TestScope.promptOf(viewModel: PreOutingViewModel): Pair<AskedAmount?, Boolean> =
        liveOuting(viewModel).run { askedAmount to isCutting }

    private fun request(prompt: LiveOutingPrompt) = PreOutingIntent.OnPromptRequested(prompt)

    @Test
    fun `each requested prompt opens`() = runTest {
        val viewModel = openLiveOuting()

        val opened = listOf(AskedAmount.DRINK_PRICE, AskedAmount.OTHER_EXPENSE, LiveOutingPrompt.Cut).map {
            viewModel.onIntent(request(it))
            promptOf(viewModel)
        }

        assertEquals(
            listOf(AskedAmount.DRINK_PRICE to false, AskedAmount.OTHER_EXPENSE to false, null to true),
            opened,
        )
    }

    @Test
    fun `a prompt requested right after a panel was closed opens`() = runTest {
        val viewModel = openLiveOuting()
        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        send(viewModel, PreOutingIntent.OnAmountDismiss)

        viewModel.onIntent(request(LiveOutingPrompt.Cut))

        assertEquals(null to true, promptOf(viewModel))
    }

    @Test
    fun `of two prompts requested quickly the last one stays, in both orders`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.onIntent(request(AskedAmount.OTHER_EXPENSE))
        viewModel.onIntent(request(LiveOutingPrompt.Cut))
        assertEquals(null to true, promptOf(viewModel))

        viewModel.onIntent(request(LiveOutingPrompt.Cut))
        viewModel.onIntent(request(AskedAmount.OTHER_EXPENSE))
        assertEquals(AskedAmount.OTHER_EXPENSE to false, promptOf(viewModel))
    }

    @Test
    fun `a prompt requested with no live outing does nothing`() = runTest {
        val saturdayMorning = AppDayClock(FixedClock(eveningOf(FRIDAY) + 9.hours), LIMA)
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        val viewModel = open(preOutingViewModel(outings, clock = saturdayMorning))
        backgroundScope.launch { viewModel.effect.collect(effects::add) }

        send(viewModel, request(LiveOutingPrompt.Cut))
        runCurrent()

        assertTrue(decisionOf(viewModel) is PreOutingDecisionState.Undecided)
        assertEquals(emptyList<PreOutingEffect>(), effects)
    }
}
