package com.emm.mybest.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.emm.mybest.core.flow.ServeWhileResumed
import com.emm.mybest.features.history.presentation.HistoryScreen
import com.emm.mybest.features.history.presentation.HistoryViewModel
import com.emm.mybest.features.photo.presentation.ComparePhotosScreen
import com.emm.mybest.features.photo.presentation.ComparePhotosViewModel
import com.emm.mybest.features.photo.presentation.PhotosCallbacks
import com.emm.mybest.features.photo.presentation.PhotosScreen
import com.emm.mybest.features.photo.presentation.PhotosViewModel
import com.emm.mybest.features.photo.presentation.viewer.PhotoViewer
import com.emm.mybest.features.preouting.presentation.PreOutingScreen
import com.emm.mybest.features.preouting.presentation.PreOutingViewModel
import com.emm.mybest.features.preouting.presentation.cut.OutingResultRequest
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPromptRequest
import com.emm.mybest.features.settings.presentation.SettingsScreen
import com.emm.mybest.features.settings.presentation.SettingsViewModel
import com.emm.mybest.features.weight.presentation.AddWeightScreen
import com.emm.mybest.features.weight.presentation.AddWeightViewModel
import com.emm.mybest.ui.components.HBottomNavigationBar
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

private val TOP_LEVEL_SCREENS = setOf(
    Screen.Home,
    Screen.WeeklySummary,
    Screen.History,
    Screen.Settings,
)

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    intentAction: String? = null,
    onConsumeAction: () -> Unit = {},
) {
    val navigationState = rememberNavigationState(
        startRoute = Screen.Home,
        topLevelRoutes = TOP_LEVEL_SCREENS,
    )
    val navigator = remember { Navigator(navigationState) }
    val currentOnConsumeAction by rememberUpdatedState(onConsumeAction)

    HandleIntentAction(
        intentAction = intentAction,
        navigator = navigator,
        onConsumeAction = currentOnConsumeAction,
    )

    OpenRequestedOutingResults(navigator)

    val entryProvider = remember(navigator) { appEntryProvider(navigator) }
    NavDisplay(
        entries = navigationState.toEntries(entryProvider),
        onBack = { navigator.goBack() },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        transitionSpec = { navigationState.currentTransition() },
        popTransitionSpec = { navigationState.currentTransition() },
        predictivePopTransitionSpec = { popTransition() },
    )
}

private fun NavigationState.currentTransition() = when (lastTransitionKind) {
    NavTransitionKind.TabSwitch -> tabSwitchTransition()
    NavTransitionKind.Pop -> popTransition()
    NavTransitionKind.Push -> pushTransition()
    NavTransitionKind.Instant -> EnterTransition.None togetherWith ExitTransition.None
}

@Composable
internal fun rememberBottomBar(current: Screen, navigator: Navigator): @Composable () -> Unit =
    remember(current, navigator) {
        {
            HBottomNavigationBar(
                currentRoute = current,
                onNavItemClick = { screen -> navigator.navigateFrom(current, screen) },
            )
        }
    }

private fun appEntryProvider(navigator: Navigator): (NavKey) -> NavEntry<NavKey> = entryProvider {
    homeEntry(navigator)
    entry<Screen.AddWeight> {
        val viewModel: AddWeightViewModel = koinViewModel()
        AddWeightScreen(
            viewModel = viewModel,
            onBackClick = { navigator.close(Screen.AddWeight) },
            onOpenSettings = { navigator.navigateFrom(Screen.AddWeight, Screen.Settings) },
            modifier = Modifier,
        )
    }
    entry<Screen.Photos> {
        val viewModel: PhotosViewModel = koinViewModel()
        PhotosScreen(
            viewModel = viewModel,
            photoCaptureFiles = koinInject(),
            callbacks = PhotosCallbacks(
                onBack = { navigator.close(Screen.Photos) },
                onOpenViewer = { photoId -> navigator.navigateFrom(Screen.Photos, Screen.PhotoViewer(photoId)) },
                onCompare = { beforeId, afterId ->
                    navigator.navigateFrom(Screen.Photos, Screen.ComparePhotos(beforeId, afterId))
                },
            ),
            modifier = Modifier,
        )
    }
    entry<Screen.History> {
        val viewModel: HistoryViewModel = koinViewModel()
        HistoryScreen(
            viewModel = viewModel,
            onSeePhotosClick = { navigator.navigateFrom(Screen.History, Screen.Photos) },
            bottomBar = rememberBottomBar(Screen.History, navigator),
            modifier = Modifier,
        )
    }
    entry<Screen.ComparePhotos> { key ->
        val viewModel: ComparePhotosViewModel = koinViewModel { parametersOf(key.beforeId, key.afterId) }
        ComparePhotosScreen(viewModel = viewModel, onBackClick = { navigator.close(key) }, modifier = Modifier)
    }
    entry<Screen.PhotoViewer> { key ->
        PhotoViewer(initialPhotoId = key.initialPhotoId, onBack = { navigator.close(key) }, modifier = Modifier)
    }
    entry<Screen.Settings> {
        val viewModel: SettingsViewModel = koinViewModel()
        SettingsScreen(
            viewModel = viewModel,
            onDebtsClick = { navigator.navigateFrom(Screen.Settings, Screen.Debts) },
            onPurchaseGoalClick = { navigator.navigateFrom(Screen.Settings, Screen.PurchaseGoal) },
            onCaptureClick = { navigator.navigateFrom(Screen.Settings, Screen.NotificationCapture) },
            bottomBar = rememberBottomBar(Screen.Settings, navigator),
            modifier = Modifier,
        )
    }
    entry<Screen.PreOuting> {
        val viewModel: PreOutingViewModel = koinViewModel()
        PreOutingScreen(
            viewModel = viewModel,
            promptRequest = koinInject(),
            onOpenPurchaseGoal = { navigator.navigateFrom(Screen.PreOuting, Screen.PurchaseGoal) },
            modifier = Modifier,
        )
    }
    debtsEntry(navigator)
    purchaseGoalEntry(navigator)
    notificationCaptureEntry(navigator)
    checkInEntry(navigator)
    outingResultEntry(navigator)
    weeklySummaryEntry(navigator)
}

@Composable
private fun OpenRequestedOutingResults(navigator: Navigator) {
    val resultRequest: OutingResultRequest = koinInject()
    ServeWhileResumed(resultRequest) { outingId -> navigator.openFromHome(Screen.OutingResult(outingId)) }
}

@Composable
private fun HandleIntentAction(
    intentAction: String?,
    navigator: Navigator,
    onConsumeAction: () -> Unit,
) {
    val currentOnConsumeAction by rememberUpdatedState(onConsumeAction)
    val homeVisibleDestination: HomeVisibleDestination = koinInject()
    val promptRequest: LiveOutingPromptRequest = koinInject()
    LaunchedEffect(intentAction) {
        if (intentAction == null) return@LaunchedEffect
        homeVisibleDestination.screenForLaunchAction(intentAction) { navigator.isStartRouteShown }
            ?.let(navigator::navigate)
        LaunchActionRule.promptFor(intentAction)?.let(promptRequest::make)
        currentOnConsumeAction()
    }
}
