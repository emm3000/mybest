package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.datetime.isInEvening
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.OutingTransaction
import com.emm.mybest.domain.outing.close
import com.emm.mybest.domain.outing.observeLiveOutingOn
import com.emm.mybest.domain.outing.totals
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.first

class CutWristbandUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val transaction: OutingTransaction,
    private val appDayClock: AppDayClock,
) {

    suspend operator fun invoke(): CutWristbandResult = transaction.run { cutLiveOuting() }

    private suspend fun cutLiveOuting(): CutWristbandResult {
        val now = appDayClock.now()
        val outing = outingRepository.observeLiveOutingOn(appDayClock.appDayOf(now)).first()
            ?: return CutWristbandResult.NoLiveOuting
        val (spent, drinks) = expenseRepository.observeInLoggedOrder(outing.id).first().totals()
        val returnTime = appDayClock.localDateTimeOf(now).time.takeIf { it.isInEvening() }
        outingRepository.close(outing.id, CheckIn(spent, drinks, returnTime, mood = null))
        return CutWristbandResult.Cut(outing.id)
    }
}
