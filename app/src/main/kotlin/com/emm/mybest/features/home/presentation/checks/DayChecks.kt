package com.emm.mybest.features.home.presentation.checks

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.datetime.longEs
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.datetime.DayOfWeek

private const val RULE_ALPHA = 0.78f
private val WAITING_MIN_HEIGHT = 48.dp
private val TICKETS_TOP_PADDING = 10.dp

@Composable
internal fun DayChecks(
    weeks: List<CheckWeek>,
    today: DayOfWeek,
    title: ChecksTitle,
    waitingCheckIn: WaitingCheckIn?,
    ground: Color,
    onToggle: (DailyCheckType) -> Unit,
    onOpenCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (waitingCheckIn != null) WaitingCheckInLine(waitingCheckIn, onOpenCheckIn)
        AnimatedContent(title, label = "checks title") { shown ->
            Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
                BasicText(shown.inWords(), style = WristbandType.label.copy(color = Color.White))
                if (shown is ChecksTitle.SinceRelapse) ReturnRule()
            }
        }
        CheckTickets(weeks, today, ground, onToggle, Modifier.padding(top = TICKETS_TOP_PADDING))
    }
}

@Composable
private fun WaitingCheckInLine(waiting: WaitingCheckIn, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val textRes = when (waiting) {
        WaitingCheckIn.OPEN_WRISTBAND -> R.string.home_open_wristband
        WaitingCheckIn.UNANSWERED_EVENING -> R.string.home_unanswered_evening
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = WAITING_MIN_HEIGHT)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text = stringResource(textRes),
            style = WristbandType.label.copy(color = Color.White, textDecoration = TextDecoration.Underline),
        )
    }
}

@Composable
private fun ReturnRule(modifier: Modifier = Modifier) {
    BasicText(
        text = stringResource(R.string.home_return_rule),
        modifier = modifier.padding(top = 2.dp),
        style = WristbandType.label.copy(
            color = Color.White.copy(alpha = RULE_ALPHA),
            fontWeight = FontWeight.Medium,
        ),
    )
}

@Composable
private fun ChecksTitle.inWords(): String = when (this) {
    ChecksTitle.OtherDays -> stringResource(R.string.home_checks_other_days)
    is ChecksTitle.Today -> stringResource(R.string.home_checks_today, dayOfWeek.longEs().lowercase())
    is ChecksTitle.SinceRelapse -> stringResource(R.string.home_since_relapse, days)
    is ChecksTitle.Returned -> pluralStringResource(R.plurals.outing_result_returned, days, days)
}
