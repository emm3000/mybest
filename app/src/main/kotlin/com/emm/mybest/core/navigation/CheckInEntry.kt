package com.emm.mybest.core.navigation

import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.features.checkin.presentation.CheckInScreen
import com.emm.mybest.features.checkin.presentation.CheckInViewModel
import com.emm.mybest.features.checkin.presentation.result.OutingResultScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EntryProviderScope<NavKey>.checkInEntry(navigator: Navigator) {
    entry<Screen.CheckIn> {
        val viewModel: CheckInViewModel = koinViewModel()
        CheckInScreen(
            viewModel = viewModel,
            onClose = { navigator.ifShown(Screen.CheckIn) { goBack() } },
            onOpenResult = { outingId -> navigator.replace(Screen.CheckIn, Screen.OutingResult(outingId)) },
            modifier = Modifier,
        )
    }
}

internal fun EntryProviderScope<NavKey>.outingResultEntry(navigator: Navigator) {
    entry<Screen.OutingResult> { key ->
        OutingResultScreen(
            viewModel = koinViewModel { parametersOf(key.outingId) },
            outingNumber = key.outingId,
            onDone = { navigator.ifShown(key) { goBack() } },
            onOpenPurchaseGoal = { navigator.ifShown(key) { navigate(Screen.PurchaseGoal) } },
            modifier = Modifier,
        )
    }
}
