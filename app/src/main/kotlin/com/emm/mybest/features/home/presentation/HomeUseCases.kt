package com.emm.mybest.features.home.presentation

import com.emm.mybest.domain.usecase.dailycheck.ObserveCheckWeeksUseCase
import com.emm.mybest.domain.usecase.dailycheck.ToggleDailyCheckUseCase
import com.emm.mybest.domain.usecase.home.ResolveHomeDestinationUseCase
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsUseCases

data class HomeUseCases(
    val observeCheckWeeks: ObserveCheckWeeksUseCase,
    val toggleDailyCheck: ToggleDailyCheckUseCase,
    val resolveDestination: ResolveHomeDestinationUseCase,
    val pastOutings: PastOutingsUseCases,
)
