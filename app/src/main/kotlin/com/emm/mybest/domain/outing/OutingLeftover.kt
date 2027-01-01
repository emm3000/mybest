package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.GoalProgress
import com.emm.mybest.domain.models.Outing

sealed interface OutingLeftover {
    data object NotOffered : OutingLeftover
    data object WithoutGoal : OutingLeftover
    data class Keepable(val outing: Outing, val goalName: String) : OutingLeftover
    data class Kept(val progress: GoalProgress) : OutingLeftover
}

internal fun Outing.leftoverOrNull(): Money? {
    val limit = limits?.money ?: return null
    val spent = checkIn?.totalSpent ?: return null
    return (limit - spent).takeIf { it > Money.ZERO }
}
