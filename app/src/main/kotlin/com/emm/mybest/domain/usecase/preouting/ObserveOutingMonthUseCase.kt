package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.datetime.YearMonthValue
import com.emm.mybest.domain.models.OutingMonth
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.repository.SetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

class ObserveOutingMonthUseCase(
    private val outingRepository: OutingRepository,
    private val setupRepository: SetupRepository,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<OutingMonth> = appDayClock.observeToday().flatMapLatest { today ->
        val month = YearMonthValue.from(today).days()
        combine(
            outingRepository.observeRange(month.start, month.endInclusive),
            setupRepository.observe(),
        ) { outings, setup ->
            OutingMonth(count = outings.size, limit = setup.monthlyOutingLimit)
        }
    }
}
