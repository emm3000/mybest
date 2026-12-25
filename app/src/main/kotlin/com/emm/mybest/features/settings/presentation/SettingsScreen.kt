package com.emm.mybest.features.settings.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.R
import com.emm.mybest.features.settings.presentation.backup.BackupFileNames
import com.emm.mybest.features.settings.presentation.backup.BackupRow
import com.emm.mybest.features.settings.presentation.goals.GoalInputSheet
import com.emm.mybest.features.settings.presentation.goals.GoalsSection
import com.emm.mybest.features.settings.presentation.links.CaptureRow
import com.emm.mybest.features.settings.presentation.links.DebtsRow
import com.emm.mybest.features.settings.presentation.links.PurchaseGoalRow
import com.emm.mybest.features.settings.presentation.reminders.ReminderPicker
import com.emm.mybest.features.settings.presentation.reminders.RemindersSection
import com.emm.mybest.ui.components.AtelierAppBar
import com.emm.mybest.ui.components.HSnackbarHost
import com.emm.mybest.ui.components.atelier.Hairline
import com.emm.mybest.ui.components.atelier.MicroLabel
import com.emm.mybest.ui.components.atelier.MicroLabelStyle
import com.emm.mybest.ui.components.atelier.MicroLabelTone
import org.koin.compose.koinInject

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onDebtsClick: () -> Unit,
    onPurchaseGoalClick: () -> Unit,
    onCaptureClick: () -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backupFileNames: BackupFileNames = koinInject()
    val snackbarHostState = remember { SnackbarHostState() }
    SettingsSnackbars(effects = viewModel.effect, snackbarHostState = snackbarHostState)
    state.openReminder?.let { field ->
        ReminderPicker(field = field, setup = state.goals.setup, onIntent = viewModel::onIntent)
    }
    state.goals.draft?.let { draft -> GoalInputSheet(draft = draft, onIntent = viewModel::onIntent) }
    Scaffold(
        modifier = modifier,
        topBar = { SettingsAppBar() },
        snackbarHost = { HSnackbarHost(snackbarHostState) },
        bottomBar = bottomBar,
    ) { paddingValues ->
        SettingsBody(
            state = state,
            newExportName = backupFileNames::newExportName,
            onIntent = viewModel::onIntent,
            onDebtsClick = onDebtsClick,
            onPurchaseGoalClick = onPurchaseGoalClick,
            onCaptureClick = onCaptureClick,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun SettingsAppBar() {
    AtelierAppBar(
        title = stringResource(R.string.settings_title),
        actions = {
            MicroLabel(
                text = stringResource(R.string.settings_app_label),
                style = MicroLabelStyle(tone = MicroLabelTone.Dim),
                modifier = Modifier.padding(end = SETTINGS_GUTTER),
            )
        },
    )
}

@Composable
private fun SettingsBody(
    state: SettingsState,
    newExportName: () -> String,
    onIntent: (SettingsIntent) -> Unit,
    onDebtsClick: () -> Unit,
    onPurchaseGoalClick: () -> Unit,
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SettingsHero()
        Hairline()
        GoalsSection(rows = state.goalRows, onIntent = onIntent)
        DebtsRow(debts = state.debts, onClick = onDebtsClick)
        PurchaseGoalRow(purchaseGoal = state.purchaseGoal, onClick = onPurchaseGoalClick)
        CaptureRow(capture = state.capture, onClick = onCaptureClick)
        RemindersSection(reminders = state.reminders, onIntent = onIntent)
        BackupRow(newExportName = newExportName, onIntent = onIntent)
        SettingsRow(
            label = stringResource(R.string.settings_onboarding_label),
            value = stringResource(R.string.settings_onboarding_value),
            onClick = { onIntent(SettingsIntent.OnReplayOnboarding) },
        )
        Hairline()
        SettingsFooter(versionLabel = state.appVersionLabel)
    }
}
