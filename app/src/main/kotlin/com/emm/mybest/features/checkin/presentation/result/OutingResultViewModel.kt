package com.emm.mybest.features.checkin.presentation.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.domain.media.ArrivalImageFiles
import com.emm.mybest.domain.media.PngImage
import com.emm.mybest.domain.outing.OutingLeftover
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.usecase.goal.KeepOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.goal.ObserveOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.outing.ObserveOutingResultUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OutingResultViewModel(
    outingId: Long,
    observeResult: ObserveOutingResultUseCase,
    observeLeftover: ObserveOutingLeftoverUseCase,
    private val keepOutingLeftover: KeepOutingLeftoverUseCase,
    private val arrivalImageFiles: ArrivalImageFiles,
) : ViewModel() {

    private val whileSubscribed = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS)
    private val leftover: StateFlow<OutingLeftover?> =
        observeLeftover(outingId).stateIn(viewModelScope, whileSubscribed, initialValue = null)

    private var keepJob: Job? = null
    private var shareJob: Job? = null

    private val _effect = effectFlow<OutingResultEffect>()
    val effect: SharedFlow<OutingResultEffect> = _effect.asSharedFlow()

    val state: StateFlow<OutingResultState?> =
        combine(observeResult(outingId), leftover.filterNotNull(), OutingResult::toState)
            .stateIn(viewModelScope, whileSubscribed, initialValue = null)

    fun onIntent(intent: OutingResultIntent) {
        when (intent) {
            OutingResultIntent.OnKeepLeftoverClick -> keepLeftover()
            OutingResultIntent.OnChooseGoalClick -> _effect.tryEmit(OutingResultEffect.OpenPurchaseGoal)
            is OutingResultIntent.OnShareArrivalClick -> shareArrival(intent.drawImage)
        }
    }

    private fun keepLeftover() {
        if (keepJob?.isActive == true) return
        val keepable = leftover.value as? OutingLeftover.Keepable ?: return
        keepJob = viewModelScope.launch {
            attempt { keepOutingLeftover(keepable.outing) }.onFailure { _effect.emit(OutingResultEffect.KeepFailed) }
        }
    }

    private fun shareArrival(drawImage: suspend () -> PngImage) {
        if (shareJob?.isActive == true) return
        val timeLabel = state.value?.arrivalTimeLabel ?: return
        shareJob = viewModelScope.launch {
            attempt { arrivalImageFiles.save(drawImage()) }
                .onSuccess { _effect.emit(OutingResultEffect.OpenShareSheet(it, timeLabel)) }
                .onFailure { _effect.emit(OutingResultEffect.ShareFailed) }
        }
    }
}
