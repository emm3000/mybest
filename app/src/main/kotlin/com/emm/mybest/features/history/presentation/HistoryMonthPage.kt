package com.emm.mybest.features.history.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mybest.features.history.presentation.calendar.CalendarGrid
import com.emm.mybest.features.history.presentation.calendar.Legend
import com.emm.mybest.features.history.presentation.logbook.LogbookList
import com.emm.mybest.ui.components.atelier.Hairline
import kotlinx.datetime.LocalDate

@Composable
internal fun HistoryMonthPage(
    state: HistoryState,
    today: LocalDate,
    onIntent: (HistoryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        HistoryMonthHero(state = state)
        Hairline()
        HistoryViewSwitch(selected = state.selectedView, onSelect = { onIntent(HistoryIntent.OnViewSelected(it)) })
        Hairline()
        when (state.selectedView) {
            HistoryView.CALENDAR -> HistoryCalendarContent(
                state = state,
                today = today,
                onDateClick = { onIntent(HistoryIntent.OnDateSelected(it)) },
            )
            HistoryView.LOGBOOK -> LogbookList(
                days = state.logbookDays,
                canWriteNote = state.canWriteNote,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun HistoryCalendarContent(
    state: HistoryState,
    today: LocalDate,
    onDateClick: (LocalDate) -> Unit,
) {
    CalendarGrid(
        month = state.selectedMonth,
        dayMarks = state.dayMarks,
        today = today,
        onDateClick = onDateClick,
    )
    Hairline()
    Legend()
}
