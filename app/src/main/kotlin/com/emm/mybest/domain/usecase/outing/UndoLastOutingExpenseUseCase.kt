package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.observeLiveOutingOn
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.first

class UndoLastOutingExpenseUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val appDayClock: AppDayClock,
) {

    suspend operator fun invoke() {
        val outing = outingRepository.observeLiveOutingOn(appDayClock.today()).first() ?: return
        expenseRepository.deleteLastAdded(outing.id)
    }
}
