package com.emm.mybest.features.history.presentation

import com.emm.mybest.features.history.presentation.logbook.LogbookRowState
import com.emm.mybest.features.history.presentation.logbook.clickIntent
import kotlinx.datetime.LocalDate

internal data class LogbookCallbacks(
    val onDayClick: (LocalDate) -> Unit,
    val onNoteClick: (Long) -> Unit,
    val onWriteNoteClick: () -> Unit,
) {

    fun onRowClick(appDay: LocalDate, row: LogbookRowState) {
        when (val intent = row.clickIntent(appDay)) {
            is HistoryIntent.OnDateSelected -> onDayClick(intent.date)
            is HistoryIntent.OnNoteClick -> onNoteClick(intent.noteId)
            HistoryIntent.OnWriteNoteClick -> onWriteNoteClick()
        }
    }
}
