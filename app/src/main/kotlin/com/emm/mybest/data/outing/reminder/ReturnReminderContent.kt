package com.emm.mybest.data.outing.reminder

import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.outing.LiveOuting

internal data class ReturnReminderContent(
    val returnTimeLabel: String,
    val isReturnInTheHourOfOne: Boolean,
    val moneyLeftLabel: String?,
)

internal fun LiveOuting.toReturnReminderContent(): ReturnReminderContent = ReturnReminderContent(
    returnTimeLabel = limits.returnTime.formatTwelveHourClock(),
    isReturnInTheHourOfOne = limits.returnTime.hour == 1,
    moneyLeftLabel = moneyLeft.takeIf { it > Money.ZERO }?.formatPenWithoutZeroCents(),
)
