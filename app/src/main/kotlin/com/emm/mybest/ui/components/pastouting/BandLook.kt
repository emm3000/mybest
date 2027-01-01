package com.emm.mybest.ui.components.pastouting

import androidx.compose.ui.graphics.Color
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandWhite
import kotlinx.datetime.LocalDate

internal data class BandLook(val color: Color, val tiltDegrees: Float, val edgeSeed: Long) {

    companion object {
        private val TILTS_IN_DEGREES = listOf(-2.6f, 1.8f, -1.2f, 2.4f, -1.9f)

        fun ofOuting(number: Long): BandLook = seededLook(WristbandColor.ofOuting(number).fill, seed = number)

        fun ofWonNight(day: LocalDate): BandLook = seededLook(WristbandWhite, seed = day.toEpochDays())

        private fun seededLook(color: Color, seed: Long): BandLook =
            BandLook(color, TILTS_IN_DEGREES[seed.mod(TILTS_IN_DEGREES.size)], edgeSeed = seed)
    }
}
