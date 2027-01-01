package com.emm.mybest.domain.usecase.goal

sealed interface KeepOutingLeftoverResult {
    data object Kept : KeepOutingLeftoverResult
    data object NoGoal : KeepOutingLeftoverResult
    data object NothingLeft : KeepOutingLeftoverResult
    data object AlreadyKept : KeepOutingLeftoverResult
}
