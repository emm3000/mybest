package com.emm.mybest.features.home.presentation.checks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.ui.components.checkLabelRes
import com.emm.mybest.ui.components.ticket.CheckTicket
import com.emm.mybest.ui.theme.AtelierBackground
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.datetime.DayOfWeek

@Composable
internal fun CheckTickets(
    weeks: List<CheckWeek>,
    today: DayOfWeek,
    ground: Color,
    onToggle: (DailyCheckType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val drankToday = stringResource(R.string.check_ticket_drank)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TicketGap)) {
        BoxWithConstraints {
            val layout = rememberTicketLayout(weeks.map { stringResource(it.type.ticketNameRes) }, maxWidth)
            Column(verticalArrangement = Arrangement.spacedBy(TicketGap)) {
                weeks.chunked(layout.ticketsPerRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(TicketGap)) {
                        row.forEach { week ->
                            CheckTicket(
                                name = stringResource(week.type.ticketNameRes),
                                doneDays = week.keptDays,
                                today = today,
                                ground = ground,
                                onToggle = { onToggle(week.type) },
                                modifier = Modifier.weight(1f),
                                nameSize = layout.nameSize,
                                offReason = drankToday.takeUnless { week.canBeAnswered },
                            )
                        }
                    }
                }
            }
        }
        if (weeks.any { !it.canBeAnswered }) NoAlcoholIsOff(drankToday)
    }
}

@Composable
private fun NoAlcoholIsOff(reason: String, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.check_ticket_no_alcohol)
    BasicText(
        text = stringResource(R.string.check_ticket_off_format, name, reason),
        modifier = modifier.clearAndSetSemantics {},
        style = WristbandType.label.copy(color = Color.White.copy(alpha = 0.78f), fontWeight = FontWeight.Medium),
    )
}

private val DailyCheckType.ticketNameRes: Int
    get() = when (this) {
        DailyCheckType.ALCOHOL -> R.string.check_ticket_no_alcohol
        DailyCheckType.GYM, DailyCheckType.DIET, DailyCheckType.ENGLISH -> checkLabelRes(this)
    }

internal val TicketGap = 8.dp

internal fun previewCheckWeeks(): List<CheckWeek> = listOf(
    CheckWeek(DailyCheckType.GYM, setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), canBeAnswered = true),
    CheckWeek(DailyCheckType.DIET, setOf(DayOfWeek.TUESDAY), canBeAnswered = true),
    CheckWeek(DailyCheckType.ALCOHOL, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), canBeAnswered = true),
    CheckWeek(DailyCheckType.ENGLISH, emptySet(), canBeAnswered = true),
)

@Preview
@Preview(fontScale = 2f)
@Composable
private fun CheckTicketsPreview() {
    CheckTickets(
        weeks = previewCheckWeeks(),
        today = DayOfWeek.THURSDAY,
        ground = AtelierBackground,
        onToggle = {},
        modifier = Modifier.background(AtelierBackground).padding(28.dp),
    )
}

@Preview
@Composable
private fun CheckTicketsAfterADrinkPreview() {
    val weeks = previewCheckWeeks().filterNot { it.type == DailyCheckType.ENGLISH }
    CheckTickets(
        weeks = weeks.map { it.copy(canBeAnswered = it.type != DailyCheckType.ALCOHOL) },
        today = DayOfWeek.THURSDAY,
        ground = AtelierBackground,
        onToggle = {},
        modifier = Modifier.background(AtelierBackground).padding(28.dp),
    )
}
