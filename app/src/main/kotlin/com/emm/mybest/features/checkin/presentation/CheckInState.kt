package com.emm.mybest.features.checkin.presentation

data class CheckInState(
    val isLoaded: Boolean = false,
    val step: CheckInStep = CheckInStep.NO_TASK,
    val dayLabel: String = "",
    val isWristbandOnSinceLastNight: Boolean = false,
    val limits: CheckInLimitsState? = null,
    val form: CheckInForm = CheckInForm(),
    val returnTimeLabel: String? = null,
    val canSave: Boolean = false,
)
