package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.observeLiveOutingOn
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class ObserveLiveOutingUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<LiveOuting?> = appDayClock.observeToday()
        .flatMapLatest { today -> outingRepository.observeLiveOutingOn(today) }
        .distinctUntilChanged()
        .flatMapLatest { outing -> observeWithExpenses(outing) }

    private fun observeWithExpenses(outing: Outing?): Flow<LiveOuting?> {
        val limits = outing?.limits ?: return flowOf(null)
        return expenseRepository.observeInLoggedOrder(outing.id)
            .map { expenses -> LiveOuting(outing.id, outing.appDay, limits, expenses) }
    }
}
