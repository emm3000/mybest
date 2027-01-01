package com.emm.mybest.features.home.presentation.checks

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

private val WIDTH = 344.dp

class TicketLayoutTest {

    private fun layoutOf(ticketCount: Int, dpPerSp: Float): TicketLayout =
        ticketLayout(ticketCount, WIDTH) { size -> Dp(size * dpPerSp) }

    @Test
    fun `names that fit keep their full size in one row`() {
        assertEquals(TicketLayout(ticketsPerRow = 3, nameSize = 16.sp), layoutOf(ticketCount = 3, dpPerSp = 4f))
    }

    @Test
    fun `the names of four tickets shrink together to stay in one row`() {
        assertEquals(TicketLayout(ticketsPerRow = 4, nameSize = 14.sp), layoutOf(ticketCount = 4, dpPerSp = 4f))
    }

    @Test
    fun `names that do not fit in one row go in pairs`() {
        assertEquals(TicketLayout(ticketsPerRow = 2, nameSize = 16.sp), layoutOf(ticketCount = 4, dpPerSp = 8f))
    }
}
