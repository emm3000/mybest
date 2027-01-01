package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val LAST_BAND_ON_SCREEN = 7

class EntranceWithoutAnimationsTest {

    @get:Rule
    val composeRule = createComposeRule(
        effectContext = object : MotionDurationScale {
            override val scaleFactor = 0f
        },
    )

    @Test
    fun with_the_animations_of_the_system_off_a_band_is_in_place_from_the_first_frame() {
        var shownEntrance = 0f
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val entrance by rememberEntrance(LAST_BAND_ON_SCREEN, isOpening = true)
            Box(Modifier.size(1.dp))
            shownEntrance = entrance
        }

        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(1f, shownEntrance)
    }
}
