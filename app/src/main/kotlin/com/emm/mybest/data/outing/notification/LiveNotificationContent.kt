package com.emm.mybest.data.outing.notification

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.outing.LiveOuting
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

internal data class LiveNotificationContent(
    val isOverMoney: Boolean,
    val moneyLeftOrOverLabel: String,
    val moneyLeftLabel: String,
    val spentCents: Int,
    val limitCents: Int,
    val drinksLeft: Int,
    val drinkPriceLabel: String?,
    val returnTimeLabel: String,
    val returnAt: Instant,
    val timeUntilRemoval: Duration,
)

internal fun LiveOuting.toNotificationContent(appDayClock: AppDayClock): LiveNotificationContent {
    val moneyLeftOrOver = if (moneyLeft.isNegative) Money.ZERO - moneyLeft else moneyLeft
    val spentWithinLimit = minOf(limits.money - moneyLeft, limits.money)
    val endOfAppDay = appDayClock.startOf(appDay.plus(1, DateTimeUnit.DAY))
    return LiveNotificationContent(
        isOverMoney = moneyLeft.isNegative,
        moneyLeftOrOverLabel = moneyLeftOrOver.formatPenWithoutZeroCents(),
        moneyLeftLabel = moneyLeft.formatPenWithoutZeroCents(),
        spentCents = spentWithinLimit.cents.toInt(),
        limitCents = limits.money.cents.toInt(),
        drinksLeft = drinksLeft.coerceAtLeast(0),
        drinkPriceLabel = drinkPrice?.formatPenWithoutZeroCents(),
        returnTimeLabel = limits.returnTime.formatTwelveHourClock(),
        returnAt = appDayClock.instantOf(appDay, limits.returnTime),
        timeUntilRemoval = (endOfAppDay - appDayClock.now()).coerceAtLeast(1.milliseconds),
    )
}
