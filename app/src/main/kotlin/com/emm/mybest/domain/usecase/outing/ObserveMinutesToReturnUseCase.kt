package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.math.ceil
import kotlin.time.DurationUnit

class ObserveMinutesToReturnUseCase(private val appDayClock: AppDayClock) {

    operator fun invoke(appDay: LocalDate, returnTime: LocalTime): Flow<Int> {
        val returnAt = appDayClock.instantOf(appDay, returnTime)
        return appDayClock.observeMinutes().map { now -> ceil((returnAt - now).toDouble(DurationUnit.MINUTES)).toInt() }
    }
}
