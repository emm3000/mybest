package com.emm.mybest.data.outing.notification

import android.content.Context
import com.emm.mybest.R

internal fun LiveNotificationContent.titleIn(context: Context): String {
    val titleRes = if (isOverMoney) R.string.live_notification_over else R.string.live_notification_left
    return context.getString(titleRes, moneyLeftOrOverLabel)
}

internal fun LiveNotificationContent.textIn(context: Context, hasDrinkFailed: Boolean): String {
    if (hasDrinkFailed) return context.getString(R.string.live_notification_drink_failed)
    if (drinksLeft == 0) return context.getString(R.string.live_notification_no_drinks, returnTimeLabel)
    return context.resources.getQuantityString(
        R.plurals.live_notification_drinks,
        drinksLeft,
        drinksLeft,
        returnTimeLabel,
    )
}

internal fun LiveNotificationContent.drinkLabelIn(context: Context): String {
    if (drinkPriceLabel == null) return context.getString(R.string.live_outing_first_drink)
    return context.getString(R.string.live_outing_next_drink, drinkPriceLabel)
}
