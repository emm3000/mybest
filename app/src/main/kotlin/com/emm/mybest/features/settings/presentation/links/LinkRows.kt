package com.emm.mybest.features.settings.presentation.links

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.emm.mybest.R
import com.emm.mybest.features.settings.presentation.SETTINGS_GUTTER
import com.emm.mybest.features.settings.presentation.SettingsRow
import com.emm.mybest.ui.components.atelier.Hairline

@Composable
internal fun DebtsRow(
    debts: DebtsRowState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsRow(
        label = stringResource(R.string.settings_debts_label),
        value = debtsText(debts),
        onClick = onClick,
        modifier = modifier,
    )
    Hairline(inset = SETTINGS_GUTTER)
}

@Composable
private fun debtsText(debts: DebtsRowState): String {
    val totalLabel = debts.totalLabel ?: return stringResource(R.string.settings_goal_unset)
    return pluralStringResource(R.plurals.settings_debts_value, debts.count, debts.count, totalLabel)
}

@Composable
internal fun PurchaseGoalRow(
    purchaseGoal: PurchaseGoalRowState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsRow(
        label = stringResource(R.string.settings_purchase_goal_label),
        value = purchaseGoalText(purchaseGoal),
        onClick = onClick,
        modifier = modifier,
    )
    Hairline(inset = SETTINGS_GUTTER)
}

@Composable
private fun purchaseGoalText(purchaseGoal: PurchaseGoalRowState): String {
    val name = purchaseGoal.name ?: return stringResource(R.string.settings_goal_unset)
    return stringResource(R.string.settings_purchase_goal_value, name, purchaseGoal.priceLabel.orEmpty())
}

@Composable
internal fun CaptureRow(
    capture: CaptureRowState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsRow(
        label = stringResource(R.string.settings_capture_label),
        value = captureText(capture),
        onClick = onClick,
        modifier = modifier,
    )
    Hairline(inset = SETTINGS_GUTTER)
}

@Composable
private fun captureText(capture: CaptureRowState): String {
    if (!capture.isActive) return stringResource(R.string.settings_capture_off)
    return pluralStringResource(R.plurals.settings_capture_active, capture.selectedAppCount, capture.selectedAppCount)
}
