package com.emm.mybest.core.navigation

import com.emm.mybest.features.summary.presentation.SummaryCallbacks

internal fun summaryCallbacks(navigator: Navigator, shown: Screen): SummaryCallbacks = SummaryCallbacks(
    onOpenSettings = { navigator.navigateFrom(shown, Screen.Settings) },
    onOpenAddWeight = { navigator.navigateFrom(shown, Screen.AddWeight) },
    onOpenDebts = { navigator.navigateFrom(shown, Screen.Debts) },
    onOpenPurchaseGoal = { navigator.navigateFrom(shown, Screen.PurchaseGoal) },
)
