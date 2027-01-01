package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.ui.components.pastouting.PastOutingBand
import com.emm.mybest.ui.components.pastouting.WonNightBand
import com.emm.mybest.ui.components.wristband.WristbandEnd

private const val LAST_STAGGERED_ORDER = 7
private const val TRAVEL_IN_SCREENS = 1.1f

@Composable
internal fun EveningBand(
    evening: PastEvening,
    order: Int,
    isOpening: Boolean,
    highestSpent: Money,
    onOpenResult: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entrance by rememberEntrance(order.coerceAtMost(LAST_STAGGERED_ORDER), isOpening)
    val slidingIn = modifier.graphicsLayer { translationX = (entrance - 1) * size.width * TRAVEL_IN_SCREENS }
    when (evening) {
        is PastEvening.ClosedOuting -> PastOutingBand(
            outingNumber = evening.outingId,
            day = evening.appDay,
            spent = evening.spent,
            highestSpent = highestSpent,
            end = if (evening.isRelapse) WristbandEnd.TORN else WristbandEnd.CLEAN,
            onClick = { onOpenResult(evening.outingId) },
            modifier = slidingIn,
        )
        is PastEvening.StayedIn -> WonNightBand(evening.appDay, slidingIn)
    }
}
