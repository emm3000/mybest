package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.features.preouting.presentation.live.LiveOutingState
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
    data class Live(val outing: LiveOutingState) : PreOutingDecisionState
    data class OutingClosed(val outingId: Long) : PreOutingDecisionState
    data class StayedIn(val nextOutingNumber: Long, val estimateLabel: String?) : PreOutingDecisionState
}
