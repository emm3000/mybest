package com.emm.mybest.domain.usecase.checkin

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class ObserveHasPendingCheckInUseCase(
    private val outingRepository: OutingRepository,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<Boolean> = appDayClock.observeToday().flatMapLatest { today ->
        outingRepository.observePending().map { pending -> pending.any { it.appDay < today } }
    }
}
