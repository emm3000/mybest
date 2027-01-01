package com.emm.mybest.features.checkin.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.usecase.checkin.CheckInTask
import com.emm.mybest.domain.usecase.checkin.RecordUnplannedOutingResult
import com.emm.mybest.domain.usecase.checkin.SaveCheckInResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CheckInViewModel(
    private val useCases: CheckInUseCases,
) : ViewModel() {

    private var isSubmitting = false
    private var isResultAcknowledged = false
    private val editedForms = MutableStateFlow(emptyMap<Long, CheckInForm>())
    private val saved = MutableStateFlow<Outing?>(null)
    private val whileObserved = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS, replayExpirationMillis = 0)
    private val task: StateFlow<CheckInTask?> = useCases.observeTask().stateIn(
        scope = viewModelScope,
        started = whileObserved,
        initialValue = null,
    )

    private val _effect = effectFlow<CheckInEffect>()
    val effect: SharedFlow<CheckInEffect> = _effect.asSharedFlow()

    val state: StateFlow<CheckInState> = saved.flatMapLatest(::observeState)
        .onCompletion { releaseAcknowledgedResult() }
        .stateIn(
            scope = viewModelScope,
            started = whileObserved,
            initialValue = CheckInState(),
        )

    fun onIntent(intent: CheckInIntent) {
        when (intent) {
            CheckInIntent.OnSaveClick -> save()
            CheckInIntent.OnWentOutYesClick -> answerYes()
            CheckInIntent.OnWentOutNoClick -> answerNo()
            CheckInIntent.OnNotNowClick -> _effect.tryEmit(CheckInEffect.Close)
            CheckInIntent.OnDoneClick -> finish()
            else -> editedForms.update { it.afterEdit(task.value, intent) }
        }
    }

    private fun observeState(saved: Outing?): Flow<CheckInState> {
        if (saved == null) return combine(task, editedForms, ::toCheckInState)
        return useCases.observeResult(saved.id).map { it.toCheckInState() }
    }

    private fun finish() {
        isResultAcknowledged = true
        _effect.tryEmit(CheckInEffect.Close)
    }

    private fun releaseAcknowledgedResult() {
        if (!isResultAcknowledged) return
        isResultAcknowledged = false
        saved.value = null
    }

    private fun submit(action: suspend () -> Unit) {
        if (isSubmitting) return
        isSubmitting = true
        viewModelScope.launch {
            try {
                action()
            } finally {
                isSubmitting = false
            }
        }
    }

    private fun save() {
        val pending = task.value as? CheckInTask.PendingOuting ?: return
        val form = pending.shownForm(editedForms.value)
        if (saved.value != null || !form.isCompleteFor(pending.outing.kind)) return
        submit {
            attempt { useCases.saveCheckIn(pending.outing, form.toDraft()) }
                .onSuccess(::onSaveResult)
                .onFailure { _effect.emit(CheckInEffect.ActionFailed) }
        }
    }

    private fun onSaveResult(result: SaveCheckInResult) {
        when (result) {
            is SaveCheckInResult.Saved -> {
                saved.value = result.outing
                editedForms.value = emptyMap()
            }
            SaveCheckInResult.InvalidMood,
            SaveCheckInResult.MissingSpend,
            SaveCheckInResult.NegativeSpend,
            SaveCheckInResult.MissingDrinks,
            SaveCheckInResult.MissingReturnTime,
            -> _effect.tryEmit(CheckInEffect.InvalidInput)
        }
    }

    private fun answerYes() {
        val question = task.value as? CheckInTask.AskUnplanned ?: return
        submit {
            attempt { useCases.recordUnplannedOuting(question.eveningAppDay) }
                .onSuccess(::onUnplannedResult)
                .onFailure { _effect.emit(CheckInEffect.ActionFailed) }
        }
    }

    private fun onUnplannedResult(result: RecordUnplannedOutingResult) {
        when (result) {
            RecordUnplannedOutingResult.Recorded -> Unit
            RecordUnplannedOutingResult.AlreadyRecorded -> _effect.tryEmit(CheckInEffect.EveningAlreadyRecorded)
        }
    }

    private fun answerNo() {
        val question = task.value as? CheckInTask.AskUnplanned ?: return
        submit {
            attempt { useCases.recordNoOuting(question.eveningAppDay) }
                .onSuccess { _effect.emit(CheckInEffect.Close) }
                .onFailure { _effect.emit(CheckInEffect.ActionFailed) }
        }
    }
}
