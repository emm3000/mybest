package com.emm.mybest.domain.outing

import com.emm.mybest.domain.models.GoalProgress
import com.emm.mybest.domain.models.Outing

sealed interface OutingLeftover {
    data object NotOffered : OutingLeftover
    data object WithoutGoal : OutingLeftover
    data class Keepable(val outing: Outing, val goalName: String) : OutingLeftover
    data class Kept(val progress: GoalProgress) : OutingLeftover
}
