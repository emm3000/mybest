package com.emm.mybest.features.preouting.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.flow.SUBSCRIPTION_TIMEOUT_MS
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.NightDecision
import com.emm.mybest.domain.models.Tonight
import com.emm.mybest.domain.usecase.preouting.ObserveContextInputsUseCase
import com.emm.mybest.domain.usecase.preouting.OfferedLimits
import com.emm.mybest.domain.usecase.preouting.PlanOutingResult
import com.emm.mybest.domain.usecase.preouting.PreOutingDecisionUseCases
import com.emm.mybest.domain.usecase.preouting.RecordWonNightResult
import com.emm.mybest.features.preouting.presentation.cut.OutingResultRequest
import com.emm.mybest.features.preouting.presentation.live.LiveOutingLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class PreOutingViewModel(
    private val observeContextInputs: ObserveContextInputsUseCase,
    private val decisions: PreOutingDecisionUseCases,
    private val liveOutingLog: LiveOutingLog,
    private val resultRequest: OutingResultRequest,
) : ViewModel() {

    private val _effect = effectFlow<PreOutingEffect>()
    val effect: SharedFlow<PreOutingEffect> = _effect.asSharedFlow()

    private val whileSubscribed = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS)
    private val tonight: StateFlow<Tonight?> = decisions.observeTonight().stateIn(viewModelScope, whileSubscribed, null)
    private val chosenLimits = MutableStateFlow<ChosenLimits?>(null)
    private var decisionJob: Job? = null

    val state: StateFlow<PreOutingState> = tonight.filterNotNull()
        .flatMapLatest(::observeDecision)
        .map(::PreOutingState)
        .stateIn(viewModelScope, whileSubscribed, PreOutingState())

    fun onIntent(intent: PreOutingIntent) {
        when (intent) {
            is PreOutingIntent.LimitsIntent -> chooseLimits(intent)
            PreOutingIntent.OnGoalPromptClick -> _effect.tryEmit(PreOutingEffect.OpenPurchaseGoal)
            PreOutingIntent.OnPutOnWristbandClick -> putOnWristband()
            PreOutingIntent.OnStayInClick -> stayIn()
            PreOutingIntent.OnSeeResultClick -> openResult()
            is PreOutingIntent.OnPromptRequested -> changeLiveOuting { openRequested(intent.prompt) }
            is PreOutingIntent.LiveOutingIntent -> changeLiveOuting { applyIntent(intent) }
        }
    }

    private fun observeDecision(tonight: Tonight): Flow<PreOutingDecisionState> = when (val decision = tonight.decision) {
        NightDecision.Undecided -> combine(observeContextInputs(), chosenLimits) { contextInputs, chosen ->
            tonight.toUndecidedState(chosen.limitsOn(tonight), contextInputs)
        }
        is NightDecision.WentOut -> liveOutingLog.observeOn(tonight.appDay).map(PreOutingDecisionState::Live)
        is NightDecision.OutingClosed -> flowOf(PreOutingDecisionState.OutingClosed(decision.outingId))
        is NightDecision.StayedIn -> flowOf(tonight.toStayedInState(decision.wonNight))
    }

    private fun chooseLimits(intent: PreOutingIntent.LimitsIntent) {
        val tonight = tonight.value ?: return
        chosenLimits.value = ChosenLimits(tonight.appDay, chosenLimits.value.limitsOn(tonight).after(intent))
    }

    private fun putOnWristband() {
        if (decisionJob?.isActive == true) return
        val limits = tonight.value?.let { chosenLimits.value.limitsOn(it) } ?: return
        decisionJob = viewModelScope.launch {
            attempt { decisions.planOuting(limits) }
                .onSuccess(::onPlanResult)
                .onFailure { _effect.emit(PreOutingEffect.ActionFailed) }
        }
    }

    private fun onPlanResult(result: PlanOutingResult) {
        when (result) {
            PlanOutingResult.Planned -> Unit
            PlanOutingResult.DayAlreadyDecided -> _effect.tryEmit(PreOutingEffect.DayAlreadyDecided)
            PlanOutingResult.NonPositiveMoney,
            PlanOutingResult.NegativeDrinks,
            PlanOutingResult.ReturnTimeInDaytime,
            -> _effect.tryEmit(PreOutingEffect.ActionFailed)
        }
    }

    private fun stayIn() {
        if (decisionJob?.isActive == true) return
        decisionJob = viewModelScope.launch {
            attempt { decisions.recordWonNight() }
                .onSuccess(::onStayInResult)
                .onFailure { _effect.emit(PreOutingEffect.ActionFailed) }
        }
    }

    private fun onStayInResult(result: RecordWonNightResult) {
        when (result) {
            is RecordWonNightResult.Recorded -> Unit
            RecordWonNightResult.NotWonNightDay -> _effect.tryEmit(PreOutingEffect.NotWonNightDay)
            RecordWonNightResult.DayAlreadyDecided -> _effect.tryEmit(PreOutingEffect.DayAlreadyDecided)
        }
    }

    private fun openResult() {
        val closed = tonight.value?.decision as? NightDecision.OutingClosed ?: return
        resultRequest.make(closed.outingId)
    }

    private fun changeLiveOuting(change: suspend LiveOutingLog.() -> PreOutingEffect?) {
        viewModelScope.launch { liveOutingLog.change()?.let { _effect.emit(it) } }
    }
}

private fun Limits.after(intent: PreOutingIntent.LimitsIntent): Limits = when (intent) {
    is PreOutingIntent.OnMoneyChange -> copy(money = intent.money)
    is PreOutingIntent.OnDrinksStep -> OfferedLimits.stepDrinks(this, intent.step)
    is PreOutingIntent.OnReturnTimeStep -> OfferedLimits.stepReturnTime(this, intent.step)
}

private data class ChosenLimits(val appDay: LocalDate, val limits: Limits)

private fun ChosenLimits?.limitsOn(tonight: Tonight): Limits =
    this?.takeIf { it.appDay == tonight.appDay }?.limits ?: tonight.startingLimits
