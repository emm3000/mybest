package com.emm.mybest.domain.models

sealed interface ContextLine {
    data object OverMonthlyLimit : ContextLine
    data class GoalPaid(val goalName: String) : ContextLine
    data class GoalShare(val goalName: String, val percent: Int) : ContextLine
    data class InstallmentPart(val debtName: String, val paymentDay: Int, val percent: Int) : ContextLine
    data object GoalPrompt : ContextLine
}
