package com.emm.mybest.features.more.presentation

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Debt
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtSummaryUseCase
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeNotificationCaptureRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MoreViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun buildViewModel(
        debts: List<Debt> = emptyList(),
        goal: PurchaseGoal? = null,
        selectedApps: Set<String> = emptySet(),
    ) = MoreViewModel(
        ObserveDebtSummaryUseCase(FakeDebtRepository(debts)),
        FakePurchaseGoalRepository(goal),
        ObserveCaptureSummaryUseCase(FakeNotificationCaptureRepository(selectedApps = selectedApps)),
    )

    private suspend fun MoreViewModel.loadedState(): MoreState = state.first { it != MoreState() }

    @Test
    fun `no row claims a value before the stored ones are read`() {
        assertEquals(MoreState(debts = null, purchaseGoal = null, capture = null), buildViewModel().state.value)
    }

    @Test
    fun `with nothing stored the debts and the goal are unset`() = runTest {
        val state = buildViewModel().loadedState()

        assertEquals(DebtsRowState(count = 0, totalLabel = null), state.debts)
        assertEquals(PurchaseGoalRowState(name = null, priceLabel = null), state.purchaseGoal)
    }

    @Test
    fun `the debts show how many there are and their total`() = runTest {
        val card = Debt(1, "Tarjeta", Money(320_000), Money(42_000), paymentDay = 15)

        assertEquals(
            DebtsRowState(count = 1, totalLabel = "S/ 3,200.00"),
            buildViewModel(debts = listOf(card)).loadedState().debts,
        )
    }

    @Test
    fun `the purchase goal shows its name and price`() = runTest {
        val goal = PurchaseGoal("Zapatillas", Money(450_00))

        assertEquals(
            PurchaseGoalRowState(name = "Zapatillas", priceLabel = "S/ 450.00"),
            buildViewModel(goal = goal).loadedState().purchaseGoal,
        )
    }

    @Test
    fun `capture is off while no app is selected`() = runTest {
        assertEquals(CaptureRowState(isActive = false, selectedAppCount = 0), buildViewModel().loadedState().capture)
    }

    @Test
    fun `capture is on with the selected app count`() = runTest {
        assertEquals(
            CaptureRowState(isActive = true, selectedAppCount = 2),
            buildViewModel(selectedApps = setOf("a", "b")).loadedState().capture,
        )
    }
}
