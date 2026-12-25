package com.emm.mybest.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.BuildConfig
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.domain.repository.UserPreferencesRepository
import com.emm.mybest.features.settings.presentation.backup.BackupTransfer
import com.emm.mybest.features.settings.presentation.goals.GoalEditor
import com.emm.mybest.features.settings.presentation.goals.toGoalRows
import com.emm.mybest.features.settings.presentation.links.LinkRowsSource
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.features.settings.presentation.reminders.toRemindersState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val goalEditor: GoalEditor,
    private val reminderEditor: ReminderEditor,
    private val backupTransfer: BackupTransfer,
    private val userPreferencesRepository: UserPreferencesRepository,
    linkRowsSource: LinkRowsSource,
    appVersionName: String = BuildConfig.VERSION_NAME,
    appVersionCode: Int = BuildConfig.VERSION_CODE,
) : ViewModel() {

    private val appVersionLabel = "v$appVersionName · $appVersionCode"

    private val _effect = effectFlow<SettingsEffect>()
    val effect = _effect.asSharedFlow()

    val state: StateFlow<SettingsState> = combine(
        goalEditor.goals,
        reminderEditor.openReminder,
        linkRowsSource.observe(),
    ) { goals, openReminder, linkRows ->
        SettingsState(
            goals = goals,
            goalRows = goals.setup.toGoalRows(),
            debts = linkRows.debts,
            purchaseGoal = linkRows.purchaseGoal,
            capture = linkRows.capture,
            reminders = goals.setup.toRemindersState(),
            openReminder = openReminder,
            appVersionLabel = appVersionLabel,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = SettingsState(appVersionLabel = appVersionLabel),
    )

    fun onIntent(intent: SettingsIntent) {
        viewModelScope.launch {
            when (intent) {
                is SettingsIntent.GoalIntent -> announce(goalEditor.applyIntent(intent))
                is SettingsIntent.ReminderIntent -> announce(reminderEditor.applyIntent(intent))
                is SettingsIntent.OnExportBackup -> announce(backupTransfer.exportTo(intent.targetUri))
                is SettingsIntent.OnImportBackup -> backupTransfer.restoreFrom(intent.sourceUri, ::announce)
                is SettingsIntent.OnNotificationsToggle -> savePreference {
                    userPreferencesRepository.updateNotificationsEnabled(intent.enabled)
                }
                SettingsIntent.OnReplayOnboarding -> savePreference {
                    userPreferencesRepository.updateOnboardingCompleted(false)
                }
            }
        }
    }

    private suspend fun announce(effect: SettingsEffect?) {
        if (effect != null) _effect.emit(effect)
    }

    private suspend fun savePreference(save: suspend () -> Unit) {
        attempt { save() }.onFailure {
            announce(SettingsEffect.ShowError(it.message ?: "No se pudo actualizar la configuración"))
        }
    }
}
