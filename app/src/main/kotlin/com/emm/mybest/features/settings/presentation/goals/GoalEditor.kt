package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.domain.validation.SetupValidationError
import com.emm.mybest.features.settings.presentation.SettingsEffect
import com.emm.mybest.features.settings.presentation.SettingsIntent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GoalEditor(
    private val observeSetupUseCase: ObserveSetupUseCase,
    private val updateSetupUseCase: UpdateSetupUseCase,
) {
    private val draft = MutableStateFlow<GoalDraft?>(null)
    private val saveLock = Mutex()

    val goals: Flow<GoalsState> = combine(observeSetupUseCase(), draft, ::GoalsState)

    suspend fun applyIntent(intent: SettingsIntent.GoalIntent): SettingsEffect? = when (intent) {
        is SettingsIntent.OnGoalOpen -> {
            draft.value = GoalDraft(intent.field, intent.field.inputIn(savedSetup()))
            null
        }
        is SettingsIntent.OnGoalInputChange -> {
            draft.update { it?.copy(input = intent.input, error = null) }
            null
        }
        SettingsIntent.OnGoalDismiss -> {
            draft.value = null
            null
        }
        SettingsIntent.OnGoalSave -> saveDraft()
        SettingsIntent.OnGoalClear -> clearGoal()
    }

    private suspend fun savedSetup(): Setup = observeSetupUseCase().first()

    private suspend fun saveDraft(): SettingsEffect? {
        val typed = draft.value ?: return null
        return saveLock.withLock {
            val changedSetup = typed.field.withInputOrNull(savedSetup(), typed.input)
            if (changedSetup == null) {
                showError(typed.field, GoalInputError.INVALID_NUMBER)
                return null
            }
            saveSetup(typed.field, changedSetup)
        }
    }

    private suspend fun clearGoal(): SettingsEffect? {
        val field = draft.value?.field ?: return null
        return saveLock.withLock { saveSetup(field, field.clearedIn(savedSetup())) }
    }

    private suspend fun saveSetup(field: GoalField, changedSetup: Setup): SettingsEffect? =
        attempt { updateSetupUseCase(changedSetup) }.fold(
            onSuccess = { errors -> showOutcome(field, errors) },
            onFailure = { SettingsEffect.GoalSaveFailed },
        )

    private fun showOutcome(field: GoalField, errors: List<SetupValidationError>): SettingsEffect? {
        if (errors.isEmpty()) {
            closeDraft(field)
            return SettingsEffect.GoalSaved
        }
        val ownError = errors.firstOrNull { it.goalField() == field } ?: return SettingsEffect.GoalSaveFailed
        showError(field, ownError.toInputError())
        return null
    }

    private fun closeDraft(field: GoalField) {
        draft.update { current -> if (current?.field == field) null else current }
    }

    private fun showError(field: GoalField, error: GoalInputError) {
        draft.update { current -> if (current?.field == field) current.copy(error = error) else current }
    }
}
