package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.money.Money
import com.emm.mybest.ui.components.wristband.WristbandEnd

data class LiveOutingState(
    val outingNumber: Long,
    val dayLabel: String,
    val isOverMoney: Boolean,
    val moneyLeftOrOver: Money,
    val moneyLimitLabel: String,
    val drinkLimit: Int,
    val drinksLeft: Int,
    val wristbandEnd: WristbandEnd,
    val returnTimeLabel: String,
    val advice: ReturnAdvice,
    val drinkPriceLabel: String?,
    val lastExpense: LastExpense?,
    val askedAmount: AskedAmount?,
    val otherAmount: LiveOutingPrompt.OtherAmount?,
    val isCutting: Boolean,
)
