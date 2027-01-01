package com.emm.mybest.features.home.presentation.checks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.emm.mybest.ui.components.ticket.CheckTicketPadding
import com.emm.mybest.ui.theme.WristbandType

internal data class TicketLayout(val ticketsPerRow: Int, val nameSize: TextUnit)

@Composable
internal fun rememberTicketLayout(names: List<String>, width: Dp): TicketLayout {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    return remember(names, width, density) {
        ticketLayout(names.size, width) { size ->
            val style = WristbandType.label.copy(fontSize = size.sp)
            with(density) { names.maxOf { measurer.measure(it, style, softWrap = false).size.width }.toDp() }
        }
    }
}

internal fun ticketLayout(ticketCount: Int, width: Dp, widestNameAt: (Int) -> Dp): TicketLayout {
    val inOneRow = largestNameSize(nameWidth(width, ticketCount), widestNameAt)
    if (inOneRow != null) return TicketLayout(ticketCount, inOneRow.sp)
    val inPairs = largestNameSize(nameWidth(width, TICKETS_IN_PAIRS), widestNameAt) ?: NAME_SIZES.last
    return TicketLayout(TICKETS_IN_PAIRS, inPairs.sp)
}

private fun nameWidth(width: Dp, ticketsPerRow: Int): Dp =
    (width - TicketGap * (ticketsPerRow - 1)) / ticketsPerRow - CheckTicketPadding * 2

private fun largestNameSize(width: Dp, widestNameAt: (Int) -> Dp): Int? =
    NAME_SIZES.firstOrNull { widestNameAt(it) <= width }

private const val TICKETS_IN_PAIRS = 2
private val NAME_SIZES = 16 downTo 12
