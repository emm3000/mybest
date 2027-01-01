package com.emm.mybest.features.more.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.R
import com.emm.mybest.ui.components.AtelierAppBar
import com.emm.mybest.ui.components.atelier.Hairline
import com.emm.mybest.ui.theme.AtelierTheme

private const val NOT_READ_YET = ""

@Composable
fun MoreScreen(
    viewModel: MoreViewModel,
    onOpen: (MoreDestination) -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        topBar = { AtelierAppBar(title = stringResource(R.string.more_title)) },
        bottomBar = bottomBar,
    ) { paddingValues ->
        MoreContent(state = state, onOpen = onOpen, modifier = Modifier.padding(paddingValues))
    }
}

@Composable
internal fun MoreContent(
    state: MoreState,
    onOpen: (MoreDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        MoreDestination.entries.forEach { destination ->
            MoreRow(
                label = stringResource(destination.labelRes),
                value = valueText(destination, state),
                onClick = { onOpen(destination) },
            )
            Hairline(inset = MORE_GUTTER)
        }
    }
}

@Composable
private fun valueText(destination: MoreDestination, state: MoreState): String? = when (destination) {
    MoreDestination.DEBTS -> debtsText(state.debts)
    MoreDestination.PURCHASE_GOAL -> purchaseGoalText(state.purchaseGoal)
    MoreDestination.CAPTURE -> captureText(state.capture)
    MoreDestination.SUMMARY,
    MoreDestination.HISTORY,
    MoreDestination.WEIGHT,
    MoreDestination.PHOTOS,
    MoreDestination.SETTINGS,
    -> null
}

@Composable
private fun debtsText(debts: DebtsRowState?): String {
    if (debts == null) return NOT_READ_YET
    val totalLabel = debts.totalLabel ?: return stringResource(R.string.more_value_unset)
    return pluralStringResource(R.plurals.more_debts_value, debts.count, debts.count, totalLabel)
}

@Composable
private fun purchaseGoalText(purchaseGoal: PurchaseGoalRowState?): String {
    if (purchaseGoal == null) return NOT_READ_YET
    val name = purchaseGoal.name ?: return stringResource(R.string.more_value_unset)
    return stringResource(R.string.more_purchase_goal_value, name, purchaseGoal.priceLabel.orEmpty())
}

@Composable
private fun captureText(capture: CaptureRowState?): String {
    if (capture == null) return NOT_READ_YET
    if (!capture.isActive) return stringResource(R.string.more_capture_off)
    return pluralStringResource(R.plurals.more_capture_active, capture.selectedAppCount, capture.selectedAppCount)
}

@Preview(backgroundColor = 0xFF0A0A0C, showBackground = true)
@Composable
private fun MoreContentPreview() {
    AtelierTheme {
        MoreContent(
            state = MoreState(
                debts = DebtsRowState(count = 2, totalLabel = "S/ 3,200.00"),
                purchaseGoal = PurchaseGoalRowState(name = "Zapatillas", priceLabel = "S/ 450.00"),
                capture = CaptureRowState(isActive = true, selectedAppCount = 2),
            ),
            onOpen = {},
        )
    }
}
