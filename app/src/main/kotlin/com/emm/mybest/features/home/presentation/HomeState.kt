package com.emm.mybest.features.home.presentation

import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsState

data class HomeState(
    val destination: HomeDestination? = null,
    val pastOutings: PastOutingsState? = null,
)
