package com.emm.mybest.ui.components.pastouting

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.emm.mybest.core.money.Money
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PastOutingBandTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val openedOutings = mutableListOf<Long>()

    @Before
    fun showBands() {
        composeTestRule.setContent {
            Column {
                Band(outingNumber = 2, LocalDate(2026, 12, 26), WristbandEnd.TORN)
                Band(outingNumber = 1, LocalDate(2026, 12, 19), WristbandEnd.CLEAN)
                WonNightBand(LocalDate(2026, 12, 18))
            }
        }
    }

    @Test
    fun aBandSaysItsDayItsAmountAndHowItEndedAndOpensItsOuting() {
        composeTestRule.onNodeWithContentDescription("Sábado 26 de diciembre, S/ 210, te pasaste.").performClick()
        composeTestRule.onNodeWithContentDescription("Sábado 19 de diciembre, S/ 210, corte limpio.").performClick()

        assertEquals(listOf(2L, 1L), openedOutings)
    }

    @Test
    fun aNightAtHomeIsNotAButton() {
        composeTestRule.onNodeWithContentDescription("Viernes 18 de diciembre, en casa.").assertHasNoClickAction()
    }

    @Composable
    private fun Band(outingNumber: Long, day: LocalDate, end: WristbandEnd) {
        PastOutingBand(
            outingNumber = outingNumber,
            day = day,
            spent = Money(cents = 210_00),
            highestSpent = Money(cents = 210_00),
            end = end,
            onClick = { openedOutings += outingNumber },
        )
    }
}
