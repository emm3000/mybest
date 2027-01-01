package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money

data class ExpenseTotals(val spent: Money, val drinks: Int)

fun List<OutingExpense>.totals() = ExpenseTotals(
    spent = fold(Money.ZERO) { sum, expense -> sum + expense.amount },
    drinks = count { it.isDrink },
)

fun List<OutingExpense>.totalsOrNull(): ExpenseTotals? = if (isEmpty()) null else totals()
