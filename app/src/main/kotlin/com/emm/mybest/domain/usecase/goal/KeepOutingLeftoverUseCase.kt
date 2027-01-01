package com.emm.mybest.domain.usecase.goal

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.leftoverOrNull
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import kotlinx.coroutines.flow.first

class KeepOutingLeftoverUseCase(
    private val purchaseGoalRepository: PurchaseGoalRepository,
    private val appDayClock: AppDayClock,
) {

    suspend operator fun invoke(outing: Outing): KeepOutingLeftoverResult {
        val leftover = outing.leftoverOrNull() ?: return KeepOutingLeftoverResult.NothingLeft
        if (purchaseGoalRepository.observeGoal().first() == null) return KeepOutingLeftoverResult.NoGoal
        val isAdded = purchaseGoalRepository.addOutingLeftoverOnce(outing.id, appDayClock.today(), leftover)
        return if (isAdded) KeepOutingLeftoverResult.Kept else KeepOutingLeftoverResult.AlreadyKept
    }
}
