package com.emm.mybest.features.photo.presentation

sealed interface PhotosEffect {
    data object SaveFailed : PhotosEffect
    data object DeleteFailed : PhotosEffect
    data class NavigateToCompare(val beforeId: String, val afterId: String) : PhotosEffect
}
