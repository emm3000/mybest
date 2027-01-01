package com.emm.mybest.features.checkin.presentation.result.leftover

import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.outing.OutingLeftover

sealed interface LeftoverState {
    data object ChooseGoal : LeftoverState
    data class Keep(val goalName: String) : LeftoverState
    data class Kept(val contributedLabel: String, val priceLabel: String, val goalName: String) : LeftoverState
}

internal fun OutingLeftover.toStateOrNull(): LeftoverState? = when (this) {
    OutingLeftover.NotOffered -> null
    OutingLeftover.WithoutGoal -> LeftoverState.ChooseGoal
    is OutingLeftover.Keepable -> LeftoverState.Keep(goalName)
    is OutingLeftover.Kept -> LeftoverState.Kept(
        contributedLabel = progress.contributed.formatPenWithoutZeroCents(),
        priceLabel = progress.goal.price.formatPenWithoutZeroCents(),
        goalName = progress.goal.name,
    )
}
