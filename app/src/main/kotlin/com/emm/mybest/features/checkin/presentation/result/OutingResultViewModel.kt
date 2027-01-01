package com.emm.mybest.features.checkin.presentation.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.usecase.outing.ObserveOutingResultUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class OutingResultViewModel(outingId: Long, observeResult: ObserveOutingResultUseCase) : ViewModel() {

    val state: StateFlow<OutingResultState?> = observeResult(outingId)
        .map(OutingResult::toState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS), initialValue = null)
}
