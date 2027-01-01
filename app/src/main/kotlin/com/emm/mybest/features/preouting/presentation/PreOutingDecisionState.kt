package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalDate

sealed interface PreOutingDecisionState {
    data object Loading : PreOutingDecisionState
    data class Undecided(
        val appDay: LocalDate,
        val outingNumber: Long,
        val limits: Limits,
        val moneyLabel: String,
        val returnTimeLabel: String,
        val contextLine: ContextLine,
        val canStayIn: Boolean,
    ) : PreOutingDecisionState
    data class WentOut(val outingNumber: Long, val limits: PlannedLimits?) : PreOutingDecisionState
    data class StayedIn(val nextOutingNumber: Long, val estimateLabel: String?) : PreOutingDecisionState

    data class PlannedLimits(val moneyLabel: String, val drinks: Int, val returnTimeLabel: String)
}
