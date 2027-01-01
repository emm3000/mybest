package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.NightDecision
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.Tonight
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.models.isWonNightDay
import com.emm.mybest.domain.outing.isLive
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.datetime.LocalDate

class ObserveTonightUseCase(
    private val outingRepository: OutingRepository,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<Tonight> = appDayClock.observeToday().flatMapLatest { today ->
        combine(
            outingRepository.observeAll(),
            outingRepository.observeWonNights(today, today),
        ) { outings, wonNights ->
            tonightOf(today, outings, wonNights.firstOrNull())
        }
    }

    private fun tonightOf(today: LocalDate, outings: List<Outing>, wonNight: WonNight?) = Tonight(
        appDay = today,
        decision = decisionOf(outings.find { it.appDay == today }, wonNight),
        canStayIn = today.isWonNightDay(),
        nextOutingNumber = (outings.maxOfOrNull { it.id } ?: 0) + 1,
        startingLimits = startingLimits(outings),
    )

    private fun startingLimits(outings: List<Outing>): Limits {
        val latest = outings.mapNotNull { it.limits }.lastOrNull() ?: return OfferedLimits.firstTime
        return OfferedLimits.nearestTo(latest)
    }

    private fun decisionOf(outing: Outing?, wonNight: WonNight?): NightDecision = when {
        outing != null && outing.isLive() -> NightDecision.WentOut(outing.id)
        outing != null -> NightDecision.OutingClosed(outing.id)
        wonNight != null -> NightDecision.StayedIn(wonNight)
        else -> NightDecision.Undecided
    }
}
