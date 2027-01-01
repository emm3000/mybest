package com.emm.mybest.domain.models

import com.emm.mybest.core.money.Money

private const val LOWEST_SHARE_PERCENT = 1
private const val HIGHEST_GOAL_SHARE_PERCENT = 99

data class ContextInputs(
    val month: OutingMonth,
    val goal: PurchaseGoal?,
    val installments: InstallmentInputs,
) {
    fun lineFor(money: Money): ContextLine {
        if (month.isNextOutingOverLimit) return ContextLine.OverMonthlyLimit
        return goal?.lineFor(money)
            ?: installments.nearestShare(money)?.toLine()
            ?: ContextLine.GoalPrompt
    }
}

private fun PurchaseGoal.lineFor(money: Money): ContextLine {
    val percent = money.percentOf(price)
    if (percent == null || money >= price) return ContextLine.GoalPaid(name)
    return ContextLine.GoalShare(name, percent.coerceIn(LOWEST_SHARE_PERCENT, HIGHEST_GOAL_SHARE_PERCENT))
}

private fun InstallmentShare.toLine(): ContextLine? {
    val percent = nightPercent ?: return null
    return ContextLine.InstallmentPart(debtName, paymentDate.day, percent.coerceAtLeast(LOWEST_SHARE_PERCENT))
}
