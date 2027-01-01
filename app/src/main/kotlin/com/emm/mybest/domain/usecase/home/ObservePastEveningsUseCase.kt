package com.emm.mybest.domain.usecase.home

import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.repository.SetupRepository
import com.emm.mybest.domain.usecase.relapse.relapsesAmong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObservePastEveningsUseCase(
    private val outingRepository: OutingRepository,
    private val setupRepository: SetupRepository,
) {
    operator fun invoke(): Flow<List<PastEvening>> = combine(
        outingRepository.observeAll(),
        outingRepository.observeAllWonNights(),
        setupRepository.observe(),
    ) { outings, wonNights, setup -> pastEveningsOf(outings, wonNights, setup.monthlyOutingLimit) }

    private fun pastEveningsOf(
        outings: List<Outing>,
        wonNights: List<WonNight>,
        monthlyOutingLimit: Int?,
    ): List<PastEvening> {
        val relapsedIds = relapsesAmong(outings, monthlyOutingLimit).mapTo(mutableSetOf()) { it.outing.id }
        val closedOutings = outings.mapNotNull { it.toClosedOuting(isRelapse = it.id in relapsedIds) }
        val eveningsIn = wonNights.map { PastEvening.StayedIn(it.appDay) }
        return (closedOutings + eveningsIn).sortedByDescending { it.appDay }
    }

    private fun Outing.toClosedOuting(isRelapse: Boolean): PastEvening.ClosedOuting? =
        checkIn?.let { PastEvening.ClosedOuting(appDay, id, it.totalSpent, isRelapse) }
}
