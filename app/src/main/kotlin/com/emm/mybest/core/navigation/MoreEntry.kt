package com.emm.mybest.core.navigation

import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.features.more.presentation.MoreScreen
import org.koin.androidx.compose.koinViewModel

internal fun EntryProviderScope<NavKey>.moreEntry(navigator: Navigator) {
    entry<Screen.More> {
        MoreScreen(
            viewModel = koinViewModel(),
            onOpen = { destination -> navigator.navigateFrom(Screen.More, destination.screen) },
            bottomBar = rememberBottomBar(Screen.More, navigator),
            modifier = Modifier,
        )
    }
}
