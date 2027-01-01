package com.emm.mybest.features.home.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.R
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsContent
import com.emm.mybest.ui.components.HSnackbarHost
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    onOpenResult: (Long) -> Unit,
    onOpenOuting: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
    routedContent: @Composable (HomeDestination, () -> Unit) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    HomeScreenEffects(viewModel, snackbarHostState)
    val destination = state.destination ?: return
    if (destination != HomeDestination.PAST_OUTINGS) {
        return routedContent(destination) { viewModel.onIntent(HomeIntent.ShowHome) }
    }
    Box(modifier.fillMaxSize()) {
        state.pastOutings?.let { pastOutings ->
            PastOutingsContent(
                state = pastOutings,
                onOpenResult = onOpenResult,
                onOpenOuting = onOpenOuting,
                onOpenCheckIn = onOpenCheckIn,
                onOpenMore = onOpenMore,
                onToggleCheck = { viewModel.onIntent(HomeIntent.ToggleDailyCheck(it)) },
            )
        }
        HSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).systemBarsPadding())
    }
}

@Composable
private fun HomeScreenEffects(viewModel: HomeViewModel, snackbarHostState: SnackbarHostState) {
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(HomeIntent.Resume)
        onPauseOrDispose {}
    }
    val checkNotSaved = stringResource(R.string.home_check_not_saved)
    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.effect.collect { effect ->
            when (effect) {
                HomeEffect.CheckNotSaved -> snackbarHostState.showSnackbar(checkNotSaved)
            }
        }
    }
}
