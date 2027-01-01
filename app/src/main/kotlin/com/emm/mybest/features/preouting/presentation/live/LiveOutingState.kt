package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.money.Money

data class LiveOutingState(
    val outingNumber: Long,
    val dayLabel: String,
    val isOverMoney: Boolean,
    val moneyLeftOrOver: Money,
    val moneyLimitLabel: String,
    val drinkLimit: Int,
    val drinksLeft: Int,
    val returnTimeLabel: String,
    val advice: ReturnAdvice,
    val drinkPriceLabel: String?,
    val lastExpense: LastExpense?,
    val askedAmount: AskedAmount?,
)
