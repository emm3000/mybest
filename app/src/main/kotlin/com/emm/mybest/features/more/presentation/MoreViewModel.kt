package com.emm.mybest.features.more.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtSummaryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MoreViewModel(
    observeDebtSummary: ObserveDebtSummaryUseCase,
    purchaseGoalRepository: PurchaseGoalRepository,
    observeCaptureSummary: ObserveCaptureSummaryUseCase,
) : ViewModel() {

    val state: StateFlow<MoreState> = combine(
        observeDebtSummary(),
        purchaseGoalRepository.observeGoal(),
        observeCaptureSummary(),
    ) { debtSummary, purchaseGoal, captureSummary ->
        MoreState(
            debts = DebtsRowState(
                count = debtSummary.count,
                totalLabel = debtSummary.totalBalance.formatPen().takeIf { debtSummary.count > 0 },
            ),
            purchaseGoal = PurchaseGoalRowState(
                name = purchaseGoal?.name,
                priceLabel = purchaseGoal?.price?.formatPen(),
            ),
            capture = CaptureRowState(
                isActive = captureSummary.isActive,
                selectedAppCount = captureSummary.selectedAppCount,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = MoreState(),
    )
}
