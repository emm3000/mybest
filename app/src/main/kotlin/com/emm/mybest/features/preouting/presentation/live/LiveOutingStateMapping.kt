package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.datetime.formatEsSpokenDate
import com.emm.mybest.core.datetime.formatHoursAndMinutes
import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.datetime.LocalDate

internal fun LiveOuting.toState(appDay: LocalDate, minutesToReturn: Int, prompt: LiveOutingPrompt?) = LiveOutingState(
    outingNumber = id,
    dayLabel = appDay.formatEsSpokenDate(),
    isOverMoney = moneyLeft.isNegative,
    moneyLeftOrOver = if (moneyLeft.isNegative) Money.ZERO - moneyLeft else moneyLeft,
    moneyLimitLabel = limits.money.formatPenWithoutZeroCents(),
    drinkLimit = limits.drinks,
    drinksLeft = drinksLeft.coerceAtLeast(0),
    wristbandEnd = if (drinkPrice == null) WristbandEnd.CLEAN else WristbandEnd.TORN,
    returnTimeLabel = limits.returnTime.formatTwelveHourClock(),
    advice = adviceAt(minutesToReturn),
    drinkPriceLabel = drinkPrice?.formatPenWithoutZeroCents(),
    lastExpense = expenses.lastOrNull()?.let { LastExpense(it.amount.formatPenWithoutZeroCents(), it.isDrink) },
    askedAmount = prompt?.askedAmount,
    otherAmount = prompt as? LiveOutingPrompt.OtherAmount,
    isCutting = prompt == LiveOutingPrompt.Cut,
)

private fun LiveOuting.adviceAt(minutesToReturn: Int): ReturnAdvice = when {
    minutesToReturn <= 0 -> ReturnAdvice.TimeToReturn
    drinksLeft <= 0 && drinkPrice != null -> ReturnAdvice.NoDrinksLeft
    else -> ReturnAdvice.TimeLeft(formatHoursAndMinutes(minutesToReturn))
}
