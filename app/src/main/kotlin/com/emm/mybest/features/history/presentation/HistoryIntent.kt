package com.emm.mybest.features.history.presentation

import com.emm.mybest.core.datetime.YearMonthValue
import kotlinx.datetime.LocalDate

sealed class HistoryIntent {
    sealed interface PhotoIntent

    data class OnMonthChange(val newMonth: YearMonthValue) : HistoryIntent()
    data class OnPhotoReplacementCaptured(val photoId: String, val uri: String) : HistoryIntent(), PhotoIntent
    data class OnViewSelected(val view: HistoryView) : HistoryIntent()

    sealed class LogbookIntent : HistoryIntent()
    data class OnDateSelected(val date: LocalDate) : LogbookIntent()
    data object OnWriteNoteClick : LogbookIntent()
    data class OnNoteClick(val noteId: Long) : LogbookIntent()

    sealed class DayDetailIntent : HistoryIntent()
    object OnDateDismiss : DayDetailIntent()
    data class OnDeleteWeight(val date: LocalDate) : DayDetailIntent()
    data class OnDeletePhoto(val photoId: String) : DayDetailIntent(), PhotoIntent

    sealed class NoteIntent : HistoryIntent()
    data class OnNoteTextChange(val text: String) : NoteIntent()
    data object OnNoteSave : NoteIntent()
    data object OnNoteDismiss : NoteIntent()
    data object OnNoteDeleteClick : NoteIntent()
    data object OnNoteDeleteConfirm : NoteIntent()
    data object OnNoteDeleteDismiss : NoteIntent()
}
