package com.emm.mybest.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.home.presentation.pastoutings.observeWith
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class HomeViewModel(
    private val useCases: HomeUseCases,
    private val appDayClock: AppDayClock,
    private val homeVisibleDestination: HomeVisibleDestination,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _effect = effectFlow<HomeEffect>()
    val effect: SharedFlow<HomeEffect> = _effect.asSharedFlow()

    private val resumes = MutableStateFlow(0)
    private var routedDestination: HomeDestination? = null
    private var dismissedDestination: HomeDestination? = null

    init {
        homeVisibleDestination.claim(this)
        appDayClock.observeToday()
            .onEach { dismissedDestination = null }
            .flatMapLatest(::observeHome)
            .onEach { _state.value = it.copy(destination = it.destination?.let(::visibleDestination)) }
            .launchIn(viewModelScope)
        state.mapNotNull { it.destination }
            .onEach { homeVisibleDestination.publish(this, it) }
            .launchIn(viewModelScope)
    }

    override fun onCleared() {
        homeVisibleDestination.clear(this)
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.ToggleDailyCheck -> toggle(intent.type)
            HomeIntent.ShowHome -> showHome()
            HomeIntent.Resume -> {
                appDayClock.noticeResume()
                resumes.update { it + 1 }
            }
        }
    }

    private fun showHome() {
        dismissedDestination = routedDestination
        _state.update { it.copy(destination = HomeDestination.PAST_OUTINGS) }
    }

    private fun visibleDestination(routed: HomeDestination): HomeDestination {
        val isOutingStartedWhileOpen =
            routed == HomeDestination.LIVE_OUTING && routedDestination !in setOf(null, routed)
        if (routed != dismissedDestination) dismissedDestination = null
        if (isOutingStartedWhileOpen) dismissedDestination = routed
        routedDestination = routed
        return if (dismissedDestination == null) routed else HomeDestination.PAST_OUTINGS
    }

    private fun toggle(type: DailyCheckType) {
        val today = appDayClock.today()
        viewModelScope.launch {
            attempt { useCases.toggleDailyCheck(today, type) }
                .onFailure { _effect.emit(HomeEffect.CheckNotSaved) }
        }
    }

    private fun observeHome(today: LocalDate): Flow<HomeState> = combine(
        resumes.flatMapLatest { useCases.resolveDestination() },
        useCases.pastOutings.observeWith(useCases.observeCheckWeeks(today)),
        ::HomeState,
    )
}
