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
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backupFileNames: BackupFileNames = koinInject()
    val snackbarHostState = remember { SnackbarHostState() }
    SettingsSnackbars(
        effects = viewModel.effect,
        backupOutcome = viewModel.backupOutcome,
        snackbarHostState = snackbarHostState,
    )
    state.openReminder?.let { field ->
        ReminderPicker(field = field, setup = state.goals.setup, onIntent = viewModel::onIntent)
    }
    state.goals.draft?.let { draft -> GoalInputSheet(draft = draft, onIntent = viewModel::onIntent) }
    Scaffold(
        modifier = modifier,
        topBar = { SettingsAppBar(onBack = onBack) },
        snackbarHost = { HSnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        SettingsBody(
            state = state,
            newExportName = backupFileNames::newExportName,
            onIntent = viewModel::onIntent,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun SettingsAppBar(onBack: () -> Unit) {
    AtelierAppBar(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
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
        RemindersSection(reminders = state.reminders, onIntent = onIntent)
        BackupRow(
            isBackupInProgress = state.isBackupInProgress,
            newExportName = newExportName,
            onIntent = onIntent,
        )
        Hairline()
        SettingsFooter(versionLabel = state.appVersionLabel)
    }
}
