package com.emm.mybest.core.navigation.stack

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.emm.mybest.core.navigation.NavTransitionKind
import com.emm.mybest.core.navigation.Navigator
import com.emm.mybest.core.navigation.Screen
import com.emm.mybest.core.navigation.popTransition
import com.emm.mybest.core.navigation.pushTransition
import com.emm.mybest.domain.usecase.home.HomeDestination

@Composable
internal fun ScreenStack(
    backStack: List<NavKey>,
    navigator: Navigator,
    homeDestination: HomeDestination?,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    modifier: Modifier = Modifier,
) {
    val shown = backStack.last()
    Box(modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = { navigator.goBack() },
            entryDecorators = rememberEntryDecorators(),
            entryProvider = entryProvider,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { navigator.currentTransition() },
            popTransitionSpec = { navigator.currentTransition() },
            predictivePopTransitionSpec = { popTransition() },
        )
        SecondTapGuard(
            opened = shown to homeDestination.takeIf { shown == Screen.Home },
            modifier = Modifier.matchParentSize(),
        )
    }
}

private fun Navigator.currentTransition() = when (lastTransitionKind) {
    NavTransitionKind.Pop -> popTransition()
    NavTransitionKind.Push -> pushTransition()
    NavTransitionKind.Instant -> EnterTransition.None togetherWith ExitTransition.None
}

@Composable
private fun rememberEntryDecorators(): List<NavEntryDecorator<NavKey>> = listOf(
    rememberSaveableStateHolderNavEntryDecorator(),
    rememberViewModelStoreNavEntryDecorator(),
)
