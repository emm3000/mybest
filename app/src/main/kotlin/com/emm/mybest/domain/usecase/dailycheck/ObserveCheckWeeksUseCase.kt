package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.core.datetime.appWeekOf
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.repository.DailyCheckRepository
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.repository.SetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

class ObserveCheckWeeksUseCase(
    private val dailyCheckRepository: DailyCheckRepository,
    private val setupRepository: SetupRepository,
    private val outingRepository: OutingRepository,
) {

    operator fun invoke(today: LocalDate): Flow<List<CheckWeek>> {
        val week = appWeekOf(today)
        return combine(
            dailyCheckRepository.observeRange(week.start, week.endInclusive),
            setupRepository.observe(),
            outingRepository.observeRange(today, today),
        ) { checks, setup, outingsOfToday ->
            val keptChecks = checks.filter { it.isKept() }
            setup.checksWithTicket().map { type ->
                val keptDays = keptChecks.filter { it.type == type }.map { it.appDay.dayOfWeek }
                CheckWeek(type, keptDays.toSet(), type.canBeAnsweredAfter(outingsOfToday))
            }
        }
    }
}

private fun Setup.checksWithTicket(): List<DailyCheckType> {
    val always = listOf(DailyCheckType.GYM, DailyCheckType.DIET, DailyCheckType.ALCOHOL)
    return if (DailyCheckType.ENGLISH in weeklyTargets) always + DailyCheckType.ENGLISH else always
}
