package com.emm.mybest.features.settings.presentation.links

import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtSummaryUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class LinkRowsSource(
    private val observeDebtSummary: ObserveDebtSummaryUseCase,
    private val purchaseGoalRepository: PurchaseGoalRepository,
    private val observeCaptureSummary: ObserveCaptureSummaryUseCase,
) {

    internal fun observe(): Flow<LinkRowsState> = combine(
        observeDebtSummary(),
        purchaseGoalRepository.observeGoal(),
        observeCaptureSummary(),
    ) { debtSummary, purchaseGoal, captureSummary ->
        LinkRowsState(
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
    }
}

internal data class LinkRowsState(
    val debts: DebtsRowState,
    val purchaseGoal: PurchaseGoalRowState,
    val capture: CaptureRowState,
)
