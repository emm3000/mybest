package com.emm.mybest.features.history.presentation

import com.emm.mybest.core.datetime.YearMonthValue
import kotlinx.datetime.LocalDate

sealed class HistoryIntent {
    sealed interface NoteIntent
    sealed interface PhotoIntent
    sealed interface NoteEditIntent : NoteIntent
    sealed interface NoteDeleteIntent : NoteIntent

    data class OnMonthChange(val newMonth: YearMonthValue) : HistoryIntent()
    data class OnPhotoReplacementCaptured(val photoId: String, val uri: String) : HistoryIntent(), PhotoIntent
    data class OnViewSelected(val view: HistoryView) : HistoryIntent()

    sealed class LogbookIntent : HistoryIntent()
    data class OnDateSelected(val date: LocalDate) : LogbookIntent()
    data object OnWriteNoteClick : LogbookIntent(), NoteEditIntent
    data class OnNoteClick(val noteId: Long) : LogbookIntent(), NoteEditIntent

    sealed class DayDetailIntent : HistoryIntent()
    object OnDateDismiss : DayDetailIntent()
    data class OnDeleteWeight(val date: LocalDate) : DayDetailIntent()
    data class OnDeletePhoto(val photoId: String) : DayDetailIntent(), PhotoIntent

    data class OnNoteTextChange(val text: String) : HistoryIntent(), NoteEditIntent
    data object OnNoteSave : HistoryIntent(), NoteEditIntent
    data object OnNoteDismiss : HistoryIntent(), NoteEditIntent
    data object OnNoteDeleteClick : HistoryIntent(), NoteDeleteIntent
    data object OnNoteDeleteConfirm : HistoryIntent(), NoteDeleteIntent
    data object OnNoteDeleteDismiss : HistoryIntent(), NoteDeleteIntent
}
