package com.emm.mybest.features.home.presentation

import com.emm.mybest.domain.models.ProgressPhoto
import com.emm.mybest.domain.models.WeightEntry
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsState
import kotlinx.datetime.LocalDate

internal data class HomeInputs(
    val today: LocalDate,
    val weights: List<WeightEntry>,
    val photos: List<ProgressPhoto>,
    val checkWeeks: List<CheckWeek>,
    val agenda: HomeAgenda,
    val pastOutings: PastOutingsState,
)
