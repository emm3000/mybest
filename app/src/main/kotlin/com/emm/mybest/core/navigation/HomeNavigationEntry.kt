package com.emm.mybest.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.core.flow.ServeWhileResumed
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.checkin.presentation.CheckInIntent
import com.emm.mybest.features.checkin.presentation.CheckInScreen
import com.emm.mybest.features.checkin.presentation.CheckInViewModel
import com.emm.mybest.features.home.presentation.HomeCallbacks
import com.emm.mybest.features.home.presentation.HomeRoutedScreen
import com.emm.mybest.features.home.presentation.HomeScreen
import com.emm.mybest.features.home.presentation.HomeShortcut
import com.emm.mybest.features.home.presentation.HomeSlots
import com.emm.mybest.features.preouting.presentation.PreOutingScreen
import com.emm.mybest.features.summary.presentation.SummaryScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

internal fun EntryProviderScope<NavKey>.homeEntry(navigator: Navigator) {
    entry<Screen.Home> {
        val checkInViewModel: CheckInViewModel = koinViewModel()
        val bottomBar = rememberBottomBar(Screen.Home, navigator)
        ServeWhileResumed(checkInViewModel.resultToOpen) { navigator.openFromHome(Screen.OutingResult(it)) }
        HomeScreen(
            callbacks = rememberHomeCallbacks(navigator),
            slots = HomeSlots(
                routedContent = { destination, onShowDailyChecks ->
                    val onLeave = {
                        checkInViewModel.onIntent(CheckInIntent.OnFormClosed)
                        onShowDailyChecks()
                    }
                    HomeRoutedScreen(onLeave, bottomBar) {
                        HomeRoutedContent(destination, checkInViewModel, onLeave, navigator)
                    }
                },
                bottomBar = bottomBar,
            ),
            modifier = Modifier,
        )
    }
}

@Composable
private fun rememberHomeCallbacks(navigator: Navigator): HomeCallbacks =
    remember(navigator) {
        HomeCallbacks(
            onWeightClick = { navigator.navigateFrom(Screen.Home, Screen.AddWeight) },
            onPhotoClick = { navigator.navigateFrom(Screen.Home, Screen.Photos) },
            onShortcutClick = { shortcut -> navigator.navigateFrom(Screen.Home, shortcut.screen()) },
            onInstallmentClick = { navigator.navigateFrom(Screen.Home, Screen.Debts) },
        )
    }

private fun HomeShortcut.screen(): Screen = when (this) {
    HomeShortcut.PRE_OUTING -> Screen.PreOuting
    HomeShortcut.CHECK_IN -> Screen.CheckIn
}

@Composable
private fun HomeRoutedContent(
    destination: HomeDestination,
    checkInViewModel: CheckInViewModel,
    onLeave: () -> Unit,
    navigator: Navigator,
) {
    when (destination) {
        HomeDestination.LIVE_OUTING, HomeDestination.PRE_OUTING -> PreOutingScreen(
            viewModel = koinViewModel(),
            promptRequest = koinInject(),
            onOpenPurchaseGoal = { navigator.navigateFrom(Screen.Home, Screen.PurchaseGoal) },
            modifier = Modifier,
        )
        HomeDestination.CHECK_IN -> CheckInScreen(
            viewModel = checkInViewModel,
            onClose = onLeave,
            modifier = Modifier,
        )
        HomeDestination.WEEKLY_SUMMARY -> SummaryScreen(
            viewModel = koinViewModel(),
            callbacks = summaryCallbacks(navigator, shown = Screen.Home),
            onBack = null,
            modifier = Modifier,
        )
        HomeDestination.DAILY_CHECKS -> Unit
    }
}
