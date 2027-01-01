package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalDate

data class LiveOuting(
    val id: Long,
    val appDay: LocalDate,
    val limits: Limits,
    val expenses: List<OutingExpense>,
) {
    val moneyLeft: Money get() = expenses.fold(limits.money) { left, expense -> left - expense.amount }

    val drinksLeft: Int get() = limits.drinks - expenses.count { it.isDrink }

    val hasDrinks: Boolean get() = expenses.any { it.isDrink }

    val drinkPrice: Money?
        get() = expenses.lastOrNull { it.isDrink }?.amount?.takeIf { it <= OutingExpense.MAX_AMOUNT }
}
