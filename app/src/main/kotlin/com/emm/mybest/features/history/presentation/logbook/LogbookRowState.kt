package com.emm.mybest.features.history.presentation.logbook

import androidx.compose.runtime.Immutable
import com.emm.mybest.features.history.presentation.HistoryIntent
import kotlinx.datetime.LocalDate

@Immutable
data class LogbookRowState(
    val label: LogbookTextPart,
    val parts: List<LogbookTextPart>,
    val isRelapse: Boolean = false,
    val noteId: Long? = null,
)

internal fun LogbookRowState.clickIntent(appDay: LocalDate): HistoryIntent.LogbookIntent {
    val openedNoteId = noteId ?: return HistoryIntent.OnDateSelected(appDay)
    return HistoryIntent.OnNoteClick(openedNoteId)
}
