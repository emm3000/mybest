package com.emm.mybest.features.more.presentation

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.core.navigation.Screen

enum class MoreDestination(@StringRes val labelRes: Int, val screen: Screen) {
    SUMMARY(R.string.more_summary, Screen.WeeklySummary),
    HISTORY(R.string.more_history, Screen.History),
    WEIGHT(R.string.more_weight, Screen.AddWeight),
    PHOTOS(R.string.more_photos, Screen.Photos),
    DEBTS(R.string.more_debts, Screen.Debts),
    PURCHASE_GOAL(R.string.more_purchase_goal, Screen.PurchaseGoal),
    CAPTURE(R.string.more_capture, Screen.NotificationCapture),
    SETTINGS(R.string.more_settings, Screen.Settings),
}
