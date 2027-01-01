package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.repository.DailyCheckRepository
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

class ToggleDailyCheckUseCase(
    private val dailyCheckRepository: DailyCheckRepository,
    private val outingRepository: OutingRepository,
) {

    suspend operator fun invoke(appDay: LocalDate, type: DailyCheckType) {
        val outings = outingRepository.observeRange(appDay, appDay).first()
        if (!type.canBeAnsweredAfter(outings)) return
        dailyCheckRepository.toggle(DailyCheck.kept(appDay, type))
    }
}
