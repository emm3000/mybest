package com.emm.mybest.features.settings.presentation.onboarding

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.features.settings.presentation.SettingsIntent
import com.emm.mybest.features.settings.presentation.SettingsSnackbars
import com.emm.mybest.features.settings.presentation.SettingsViewModel
import com.emm.mybest.features.settings.presentation.goals.GoalInputSheet
import com.emm.mybest.features.settings.presentation.goals.GoalsSection
import com.emm.mybest.features.settings.presentation.links.DebtsRow
import com.emm.mybest.features.settings.presentation.links.PurchaseGoalRow
import com.emm.mybest.features.settings.presentation.reminders.ReminderPicker
import com.emm.mybest.features.settings.presentation.reminders.RemindersSection
import org.koin.androidx.compose.koinViewModel

@Composable
fun SetupSectionContent(
    section: SetupSection,
    snackbarHostState: SnackbarHostState,
    onDebtsClick: () -> Unit,
    onPurchaseGoalClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SettingsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsSnackbars(effects = viewModel.effect, snackbarHostState = snackbarHostState)
    state.openReminder?.let { field ->
        ReminderPicker(field = field, setup = state.goals.setup, onIntent = viewModel::onIntent)
    }
    state.goals.draft?.let { draft -> GoalInputSheet(draft = draft, onIntent = viewModel::onIntent) }
    DismissEditorsOnLeave(section = section, onIntent = viewModel::onIntent)
    Column(modifier = modifier) {
        if (section.fields.isNotEmpty()) {
            GoalsSection(rows = state.sectionRows.getValue(section), onIntent = viewModel::onIntent)
        }
        if (section.hasMoneyRows) {
            DebtsRow(debts = state.debts, onClick = onDebtsClick)
            PurchaseGoalRow(purchaseGoal = state.purchaseGoal, onClick = onPurchaseGoalClick)
        }
        if (section.hasReminders) {
            RemindersSection(reminders = state.reminders, onIntent = viewModel::onIntent)
        }
    }
}

@Composable
private fun DismissEditorsOnLeave(
    section: SetupSection,
    onIntent: (SettingsIntent) -> Unit,
) {
    val activity = LocalActivity.current
    DisposableEffect(section) {
        onDispose {
            val isRecreatingScreen = activity?.isChangingConfigurations == true
            if (isRecreatingScreen) return@onDispose
            onIntent(SettingsIntent.OnGoalDismiss)
            onIntent(SettingsIntent.OnReminderDismiss)
        }
    }
}
