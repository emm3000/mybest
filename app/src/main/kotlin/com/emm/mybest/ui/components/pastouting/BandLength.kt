package com.emm.mybest.ui.components.pastouting

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.emm.mybest.core.money.Money

private const val SHORTEST_IN_SCREENS = 0.5f
private val ROOM_FOR_TEAR_AND_TILT = 12.dp

internal fun shareOfHighest(spent: Money, highestSpent: Money): Float {
    if (highestSpent == Money.ZERO) return 0f
    return spent.cents.toFloat() / highestSpent.cents
}

internal fun bandLength(share: Float, screenWidth: Dp): Dp =
    lerp(screenWidth * SHORTEST_IN_SCREENS, screenWidth - ROOM_FOR_TEAR_AND_TILT, share)
