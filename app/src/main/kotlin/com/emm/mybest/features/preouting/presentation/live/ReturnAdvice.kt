package com.emm.mybest.features.preouting.presentation.live

sealed interface ReturnAdvice {
    data class TimeLeft(val label: String) : ReturnAdvice
    data object NoDrinksLeft : ReturnAdvice
    data object TimeToReturn : ReturnAdvice
}
