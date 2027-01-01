package com.emm.mybest.domain.usecase.outing

sealed interface LogOutingExpenseResult {
    data object Logged : LogOutingExpenseResult
    data object NonPositiveAmount : LogOutingExpenseResult
    data object AmountAboveMaximum : LogOutingExpenseResult
    data object NoLiveOuting : LogOutingExpenseResult
}
