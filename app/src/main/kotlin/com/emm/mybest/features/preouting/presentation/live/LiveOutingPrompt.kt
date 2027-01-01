package com.emm.mybest.features.preouting.presentation.live

sealed interface LiveOutingPrompt {
    data object Cut : LiveOutingPrompt
}
