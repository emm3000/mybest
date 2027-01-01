package com.emm.mybest.features.home.presentation.pastoutings

import com.emm.mybest.domain.usecase.checkin.ObserveCheckInTaskUseCase
import com.emm.mybest.domain.usecase.goal.ObserveGoalProgressUseCase
import com.emm.mybest.domain.usecase.home.ObservePastEveningsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveTonightUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase

data class PastOutingsUseCases(
    val observePastEvenings: ObservePastEveningsUseCase,
    val observeGoalProgress: ObserveGoalProgressUseCase,
    val observeTonight: ObserveTonightUseCase,
    val observeCheckInTask: ObserveCheckInTaskUseCase,
    val observeReturnTimes: ObserveReturnTimesUseCase,
)
