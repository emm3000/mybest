package com.emm.mybest.features.more.presentation

data class MoreState(
    val debts: DebtsRowState? = null,
    val purchaseGoal: PurchaseGoalRowState? = null,
    val capture: CaptureRowState? = null,
)
