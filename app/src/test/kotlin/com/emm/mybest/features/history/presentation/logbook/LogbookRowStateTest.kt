package com.emm.mybest.features.history.presentation.logbook

import com.emm.mybest.features.history.presentation.HistoryIntent
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

private val APP_DAY = LocalDate(2026, 11, 6)
private val LABEL = LogbookTextPart.Text("02:30")

class LogbookRowStateTest {

    @Test
    fun `a note row leads to its note`() {
        val row = LogbookRowState(label = LABEL, parts = emptyList(), noteId = 7)

        assertEquals(HistoryIntent.OnNoteClick(7), row.clickIntent(APP_DAY))
    }

    @Test
    fun `an event row leads to its app day`() {
        val row = LogbookRowState(label = LABEL, parts = emptyList())

        assertEquals(HistoryIntent.OnDateSelected(APP_DAY), row.clickIntent(APP_DAY))
    }
}
