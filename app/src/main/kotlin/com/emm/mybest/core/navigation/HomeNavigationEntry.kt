package com.emm.mybest.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.core.flow.ServeWhileResumed
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.checkin.presentation.CheckInIntent
import com.emm.mybest.features.checkin.presentation.CheckInScreen
import com.emm.mybest.features.checkin.presentation.CheckInViewModel
import com.emm.mybest.features.home.presentation.HomeRoutedScreen
import com.emm.mybest.features.home.presentation.HomeScreen
import com.emm.mybest.features.preouting.presentation.PreOutingScreen
import com.emm.mybest.features.summary.presentation.SummaryScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

internal fun EntryProviderScope<NavKey>.homeEntry(navigator: Navigator) {
    entry<Screen.Home> {
        val checkInViewModel: CheckInViewModel = koinViewModel()
        ServeWhileResumed(checkInViewModel.resultToOpen) { navigator.openFromHome(Screen.OutingResult(it)) }
        HomeScreen(
            onOpenResult = { navigator.navigateFrom(Screen.Home, Screen.OutingResult(it)) },
            onOpenOuting = { navigator.navigateFrom(Screen.Home, Screen.PreOuting) },
            onOpenCheckIn = { navigator.navigateFrom(Screen.Home, Screen.CheckIn) },
            onOpenMore = { navigator.navigateFrom(Screen.Home, Screen.More) },
            modifier = Modifier,
        ) { destination, onShowHome ->
            val onLeave = {
                checkInViewModel.onIntent(CheckInIntent.OnFormClosed)
                onShowHome()
            }
            BackHandler(onBack = onLeave)
            HomeRoutedContent(destination, checkInViewModel, onLeave, navigator)
        }
    }
}

@Composable
private fun HomeRoutedContent(
    destination: HomeDestination,
    checkInViewModel: CheckInViewModel,
    onLeave: () -> Unit,
    navigator: Navigator,
) {
    when (destination) {
        HomeDestination.LIVE_OUTING -> PreOutingScreen(
            viewModel = koinViewModel(),
            promptRequest = koinInject(),
            onOpenPurchaseGoal = { navigator.navigateFrom(Screen.Home, Screen.PurchaseGoal) },
            modifier = Modifier,
        )
        HomeDestination.CHECK_IN -> HomeRoutedScreen(onLeave) {
            CheckInScreen(viewModel = checkInViewModel, onClose = onLeave, modifier = Modifier)
        }
        HomeDestination.WEEKLY_SUMMARY -> HomeRoutedScreen(onLeave) {
            SummaryScreen(
                viewModel = koinViewModel(),
                callbacks = summaryCallbacks(navigator, shown = Screen.Home),
                onBack = null,
                modifier = Modifier,
            )
        }
        HomeDestination.PAST_OUTINGS -> Unit
    }
}
