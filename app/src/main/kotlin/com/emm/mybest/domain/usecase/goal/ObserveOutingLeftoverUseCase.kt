package com.emm.mybest.domain.usecase.goal

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.GoalProgress
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.OutingLeftover
import com.emm.mybest.domain.outing.leftoverOrNull
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveOutingLeftoverUseCase(
    private val outingRepository: OutingRepository,
    private val observeGoalProgress: ObserveGoalProgressUseCase,
) {

    operator fun invoke(outingId: Long): Flow<OutingLeftover> = combine(
        outingRepository.observeAll(),
        observeGoalProgress(),
    ) { outings, progress -> leftoverOf(outings.find { it.id == outingId }, progress) }

    private fun leftoverOf(outing: Outing?, progress: GoalProgress?): OutingLeftover = when {
        outing?.leftoverOrNull() == null -> OutingLeftover.NotOffered
        progress == null -> OutingLeftover.WithoutGoal
        progress.contributions.any { it.outingId == outing.id } -> OutingLeftover.Kept(progress)
        progress.left == Money.ZERO -> OutingLeftover.NotOffered
        else -> OutingLeftover.Keepable(outing, progress.goal.name)
    }
}
