package com.emm.mybest.ui.components.pastouting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.datetime.formatEsSpokenDate
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.theme.WristbandColor
import kotlinx.datetime.LocalDate

@Composable
fun PastOutingBand(
    outingNumber: Long,
    day: LocalDate,
    spent: Money,
    highestSpent: Money,
    end: WristbandEnd,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spentLabel = spent.formatPenWithoutZeroCents()
    val sentence = when (end) {
        WristbandEnd.CLEAN -> R.string.past_outing_clean_description
        WristbandEnd.TORN -> R.string.past_outing_torn_description
    }
    val spoken = stringResource(sentence, day.formatEsSpokenDate(), spentLabel)
    PrintedBand(
        headline = spentLabel,
        day = day,
        look = BandLook.ofOuting(outingNumber),
        share = shareOfHighest(spent, highestSpent),
        end = end,
        modifier = modifier
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken },
    )
}

@Preview
@Composable
private fun PastOutingBandsPreview() {
    Column(Modifier.background(WristbandColor.ofOuting(number = 6).ground).padding(vertical = 64.dp)) {
        BandSample(outingNumber = 5, day = "2026-12-26", cents = 210_00, end = WristbandEnd.TORN)
        BandSample(outingNumber = 4, day = "2026-12-19", cents = 95_00, end = WristbandEnd.CLEAN)
        WonNightBand(LocalDate.parse("2026-12-18"))
        BandSample(outingNumber = 3, day = "2026-12-12", cents = 1_234_50, end = WristbandEnd.TORN)
        BandSample(outingNumber = 2, day = "2026-12-05", cents = 65_50, end = WristbandEnd.CLEAN)
        BandSample(outingNumber = 1, day = "2026-11-28", cents = 0, end = WristbandEnd.CLEAN)
    }
}

@Composable
private fun BandSample(
    outingNumber: Long,
    day: String,
    cents: Long,
    end: WristbandEnd,
    modifier: Modifier = Modifier,
) {
    PastOutingBand(
        outingNumber = outingNumber,
        day = LocalDate.parse(day),
        spent = Money(cents),
        highestSpent = Money(cents = 1_234_50),
        end = end,
        onClick = {},
        modifier = modifier,
    )
}
