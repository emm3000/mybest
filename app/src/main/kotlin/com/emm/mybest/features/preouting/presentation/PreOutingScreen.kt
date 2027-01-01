package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.R
import com.emm.mybest.core.flow.ServeWhileResumed
import com.emm.mybest.features.preouting.presentation.live.LiveOutingContent
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPromptRequest
import com.emm.mybest.ui.components.HSnackbarHost
import kotlinx.coroutines.launch

@Composable
fun PreOutingScreen(
    viewModel: PreOutingViewModel,
    promptRequest: LiveOutingPromptRequest,
    onOpenPurchaseGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    PreOutingEffects(viewModel, snackbarHostState, onOpenPurchaseGoal)
    ServeWhileResumed(promptRequest) { prompt -> viewModel.onIntent(PreOutingIntent.OnPromptRequested(prompt)) }
    Box(modifier.fillMaxSize()) {
        PreOutingContent(state.decision, viewModel::onIntent)
        HSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).liftedAboveKeyboard().systemBarsPadding(),
        )
    }
}

@Composable
internal fun PreOutingContent(
    decision: PreOutingDecisionState,
    onIntent: (PreOutingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (decision) {
        PreOutingDecisionState.Loading -> Unit
        is PreOutingDecisionState.Undecided -> LimitsContent(decision, onIntent, modifier)
        is PreOutingDecisionState.Live -> LiveOutingContent(decision.outing, onIntent, modifier)
        is PreOutingDecisionState.OutingClosed -> ClosedOutingContent(
            outingNumber = decision.outingId,
            onSeeResultClick = { onIntent(PreOutingIntent.OnSeeResultClick) },
            modifier = modifier,
        )
        is PreOutingDecisionState.StayedIn -> StayedInContent(
            nextOutingNumber = decision.nextOutingNumber,
            estimateLabel = decision.estimateLabel,
            modifier = modifier,
        )
    }
}

@Composable
private fun PreOutingEffects(
    viewModel: PreOutingViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenPurchaseGoal: () -> Unit,
) {
    val currentOnOpenPurchaseGoal by rememberUpdatedState(onOpenPurchaseGoal)
    val dayAlreadyDecidedMessage = stringResource(R.string.pre_outing_day_already_decided)
    val notWonNightDayMessage = stringResource(R.string.pre_outing_not_won_night_day)
    val actionFailedMessage = stringResource(R.string.pre_outing_action_failed)
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                PreOutingEffect.OpenPurchaseGoal -> currentOnOpenPurchaseGoal()
                PreOutingEffect.DayAlreadyDecided -> launch { snackbarHostState.showSnackbar(dayAlreadyDecidedMessage) }
                PreOutingEffect.NotWonNightDay -> launch { snackbarHostState.showSnackbar(notWonNightDayMessage) }
                PreOutingEffect.ActionFailed -> launch { snackbarHostState.showSnackbar(actionFailedMessage) }
            }
        }
    }
}
