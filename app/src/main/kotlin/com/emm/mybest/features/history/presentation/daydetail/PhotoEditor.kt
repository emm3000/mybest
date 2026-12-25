package com.emm.mybest.features.history.presentation.daydetail

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.usecase.photo.DeletePhotoUseCase
import com.emm.mybest.domain.usecase.photo.ReplacePhotoResult
import com.emm.mybest.domain.usecase.photo.ReplacePhotoUseCase
import com.emm.mybest.features.history.presentation.HistoryEffect
import com.emm.mybest.features.history.presentation.HistoryIntent

class PhotoEditor(
    private val deletePhotoUseCase: DeletePhotoUseCase,
    private val replacePhotoUseCase: ReplacePhotoUseCase,
) {
    suspend fun applyIntent(intent: HistoryIntent.PhotoIntent): HistoryEffect? = when (intent) {
        is HistoryIntent.OnDeletePhoto -> {
            deletePhotoUseCase(intent.photoId)
            null
        }
        is HistoryIntent.OnPhotoReplacementCaptured -> replacePhoto(intent.photoId, intent.uri)
    }

    private suspend fun replacePhoto(photoId: String, newPhotoUri: String): HistoryEffect =
        attempt { replacePhotoUseCase(photoId, newPhotoUri) }
            .fold(onSuccess = ::toReplaceEffect, onFailure = { HistoryEffect.PhotoReplaceFailed })

    private fun toReplaceEffect(result: ReplacePhotoResult): HistoryEffect = when (result) {
        ReplacePhotoResult.Replaced -> HistoryEffect.PhotoReplaced
        ReplacePhotoResult.PhotoNotFound -> HistoryEffect.PhotoNotFound
    }
}
