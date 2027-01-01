package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.R
import com.emm.mybest.features.checkin.presentation.result.arrival.openShareSheet
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor
import kotlinx.coroutines.launch

@Composable
fun OutingResultScreen(
    viewModel: OutingResultViewModel,
    outingNumber: Long,
    onDone: () -> Unit,
    onOpenPurchaseGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    OutingResultEffects(viewModel, snackbarHostState, onOpenPurchaseGoal)
    Box(modifier.fillMaxSize().wristbandMaterial(WristbandColor.ofOuting(outingNumber).fill)) {
        result?.let {
            OutingResultContent(it, viewModel::onIntent, onDone, snackbarHostState = snackbarHostState)
        }
    }
}

@Composable
private fun OutingResultEffects(
    viewModel: OutingResultViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenPurchaseGoal: () -> Unit,
) {
    val currentOnOpenPurchaseGoal by rememberUpdatedState(onOpenPurchaseGoal)
    val keepFailedMessage = stringResource(R.string.outing_result_keep_failed)
    val shareFailedMessage = stringResource(R.string.outing_result_share_failed)
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                OutingResultEffect.OpenPurchaseGoal -> currentOnOpenPurchaseGoal()
                OutingResultEffect.KeepFailed -> launch { snackbarHostState.showSnackbar(keepFailedMessage) }
                is OutingResultEffect.OpenShareSheet -> {
                    val isAlreadyCovered = !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    if (isAlreadyCovered) return@collect
                    val text = resources.getString(R.string.arrival_share_text, effect.timeLabel)
                    if (context.openShareSheet(effect.imageUri, text)) return@collect
                    launch { snackbarHostState.showSnackbar(shareFailedMessage) }
                }
                OutingResultEffect.ShareFailed -> launch { snackbarHostState.showSnackbar(shareFailedMessage) }
            }
        }
    }
}
