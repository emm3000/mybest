package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.core.datetime.EVENING_START
import com.emm.mybest.core.datetime.MINUTES_PER_DAY
import com.emm.mybest.core.datetime.SECONDS_PER_MINUTE
import com.emm.mybest.core.datetime.minutesIntoEvening
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.MoneyLimitScale
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalTime
import kotlin.math.abs

object OfferedLimits {

    private const val FIRST_TIME_SOLES = 120
    private const val FIRST_TIME_DRINKS = 3
    private const val FIRST_TIME_RETURN_HOUR = 2
    private const val MOST_DRINKS = 10
    private const val RETURN_TIME_COUNT = 22
    private const val RETURN_TIME_STEP_MINUTES = 30

    val firstTime = Limits(
        money = Money(FIRST_TIME_SOLES * Money.CENTS_PER_SOL),
        drinks = FIRST_TIME_DRINKS,
        returnTime = LocalTime(FIRST_TIME_RETURN_HOUR, 0),
    )

    val returnTimes: List<LocalTime> = List(RETURN_TIME_COUNT) { index ->
        val minuteOfDay = EVENING_START.toSecondOfDay() / SECONDS_PER_MINUTE + index * RETURN_TIME_STEP_MINUTES
        LocalTime.fromSecondOfDay(minuteOfDay % MINUTES_PER_DAY * SECONDS_PER_MINUTE)
    }

    fun nearestTo(limits: Limits): Limits = Limits(
        money = MoneyLimitScale.nearestTo(limits.money),
        drinks = limits.drinks.coerceIn(0, MOST_DRINKS),
        returnTime = nearestReturnTime(limits.returnTime),
    )

    fun stepDrinks(limits: Limits, step: Int): Limits =
        limits.copy(drinks = (limits.drinks + step).coerceIn(0, MOST_DRINKS))

    fun stepReturnTime(limits: Limits, step: Int): Limits {
        val index = returnTimes.indexOf(nearestReturnTime(limits.returnTime))
        return limits.copy(returnTime = returnTimes[(index + step).coerceIn(returnTimes.indices)])
    }

    private fun nearestReturnTime(time: LocalTime): LocalTime =
        returnTimes.minBy { abs(it.minutesIntoEvening() - time.minutesIntoEvening()) }
}
