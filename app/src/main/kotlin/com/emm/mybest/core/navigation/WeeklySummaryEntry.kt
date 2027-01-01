package com.emm.mybest.core.navigation

import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.features.summary.presentation.SummaryCallbacks
import com.emm.mybest.features.summary.presentation.SummaryScreen
import com.emm.mybest.features.summary.presentation.SummaryViewModel
import org.koin.androidx.compose.koinViewModel

internal fun EntryProviderScope<NavKey>.weeklySummaryEntry(navigator: Navigator) {
    entry<Screen.WeeklySummary> {
        val viewModel: SummaryViewModel = koinViewModel()
        SummaryScreen(
            viewModel = viewModel,
            callbacks = summaryCallbacks(navigator, shown = Screen.WeeklySummary),
            onBack = { navigator.close(Screen.WeeklySummary) },
            modifier = Modifier,
        )
    }
}

internal fun summaryCallbacks(navigator: Navigator, shown: Screen): SummaryCallbacks = SummaryCallbacks(
    onOpenSettings = { navigator.navigateFrom(shown, Screen.Settings) },
    onOpenAddWeight = { navigator.navigateFrom(shown, Screen.AddWeight) },
    onOpenDebts = { navigator.navigateFrom(shown, Screen.Debts) },
    onOpenPurchaseGoal = { navigator.navigateFrom(shown, Screen.PurchaseGoal) },
)
