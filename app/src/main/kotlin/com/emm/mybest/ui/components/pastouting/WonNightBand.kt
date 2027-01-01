package com.emm.mybest.ui.components.pastouting

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.mybest.R
import com.emm.mybest.core.datetime.formatEsSpokenDate
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.datetime.LocalDate

private const val WON_NIGHT_SHARE = 0.3f

@Composable
fun WonNightBand(day: LocalDate, modifier: Modifier = Modifier) {
    val spoken = stringResource(R.string.won_night_description, day.formatEsSpokenDate())
    PrintedBand(
        headline = stringResource(R.string.won_night_band),
        day = day,
        look = BandLook.ofWonNight(day),
        share = WON_NIGHT_SHARE,
        end = WristbandEnd.CLEAN,
        modifier = modifier.semantics { contentDescription = spoken },
    )
}
