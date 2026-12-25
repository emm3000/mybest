package com.emm.mybest.features.settings.presentation.reminders

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.features.settings.presentation.SettingsEffect
import com.emm.mybest.features.settings.presentation.SettingsIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

class ReminderEditor(
    private val observeSetupUseCase: ObserveSetupUseCase,
    private val updateSetupUseCase: UpdateSetupUseCase,
) {
    private val _openReminder = MutableStateFlow<ReminderField?>(null)
    val openReminder: StateFlow<ReminderField?> = _openReminder.asStateFlow()

    private val saveLock = Mutex()

    suspend fun applyIntent(intent: SettingsIntent.ReminderIntent): SettingsEffect? = when (intent) {
        is SettingsIntent.OnReminderOpen -> {
            _openReminder.value = intent.field
            null
        }
        SettingsIntent.OnReminderDismiss -> {
            _openReminder.value = null
            null
        }
        is SettingsIntent.OnReminderTimeChange -> saveTime(LocalTime(intent.hour, intent.minute))
        is SettingsIntent.OnWeighInDayChange -> saveWeighInDay(intent.day)
        is SettingsIntent.OnReminderClear -> clearReminder(intent.field)
        is SettingsIntent.OnPhotoReminderToggle -> saveSetup { it.copy(isPhotoReminderEnabled = intent.isEnabled) }
    }

    private suspend fun saveTime(time: LocalTime): SettingsEffect? {
        val field = _openReminder.value ?: return null
        _openReminder.value = null
        return saveSetup { field.withTime(it, time) }
    }

    private suspend fun saveWeighInDay(day: DayOfWeek): SettingsEffect? {
        _openReminder.value = null
        return saveSetup { it.copy(weighInDay = day) }
    }

    private suspend fun clearReminder(field: ReminderField): SettingsEffect? = saveSetup {
        if (field == ReminderField.WEIGH_IN_DAY) it.copy(weighInDay = null) else field.withTime(it, null)
    }

    private suspend fun saveSetup(change: (Setup) -> Setup): SettingsEffect? = saveLock.withLock {
        attempt { updateSetupUseCase(change(observeSetupUseCase().first())) }.fold(
            onSuccess = { errors -> if (errors.isEmpty()) null else SettingsEffect.ReminderSaveFailed },
            onFailure = { SettingsEffect.ReminderSaveFailed },
        )
    }
}
