package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.domain.models.ContextInputs
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveContextInputsUseCase(
    private val observeOutingMonth: ObserveOutingMonthUseCase,
    private val purchaseGoalRepository: PurchaseGoalRepository,
    private val observeInstallmentInputs: ObserveInstallmentInputsUseCase,
) {

    operator fun invoke(): Flow<ContextInputs> = combine(
        observeOutingMonth(),
        purchaseGoalRepository.observeGoal(),
        observeInstallmentInputs(),
        ::ContextInputs,
    )
}
