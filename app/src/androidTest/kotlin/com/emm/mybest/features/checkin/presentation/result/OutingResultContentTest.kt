package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.features.checkin.presentation.result.leftover.LeftoverState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OutingResultContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val result = OutingResultState(
        outingNumber = 1,
        dayLabel = "Viernes 6 de noviembre",
        headline = ResultHeadline.Over("S/ 30", daysToReturn = null),
        leftover = null,
        marks = listOf(
            LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 150", isKept = false)),
            LimitMark(LimitKind.DRINKS, "3", RecordedValue("1", isKept = true)),
            LimitMark(LimitKind.RETURN_TIME, "2:00", recorded = null),
        ),
        costliestHour = null,
        arrivalTimeLabel = null,
    )

    @Test
    fun eachMarkIsReadAsWordsTogetherWithItsLimit() {
        composeTestRule.setContent { OutingResultContent(result, onIntent = {}, onDone = {}) }

        assertRowReads("No cumplido", "Plata", "S/ 150 de S/ 120")
        assertRowReads("Cumplido", "Tragos", "1 de 3")
        assertRowReads("Sin dato", "Hora", "Sin marcar")
    }

    @Test
    fun theReturnLineInvitesUntilThereIsAReturn() {
        val returned = result.copy(headline = ResultHeadline.Over("S/ 30", daysToReturn = 1))

        composeTestRule.setContent { OutingResultContent(returned, onIntent = {}, onDone = {}) }

        composeTestRule.onNodeWithText("Volviste en 1 día.").assertExists()
        composeTestRule.onNodeWithText("Ya pasó.", substring = true).assertDoesNotExist()
    }

    @Test
    fun listoClosesTheResult() {
        var closed = 0
        composeTestRule.setContent { OutingResultContent(result, onIntent = {}, onDone = { closed++ }) }

        composeTestRule.onNodeWithText("Listo").assertHasClickAction().performClick()

        composeTestRule.runOnIdle { assertEquals(1, closed) }
    }

    @Test
    fun theLeftoverIsKeptWithOneTapAndThenReadsAsKept() {
        val left = result.copy(headline = ResultHeadline.Left("S/ 40"), leftover = LeftoverState.Keep("Bicicleta"))
        val sent = mutableListOf<OutingResultIntent>()
        var shown by mutableStateOf(left)
        composeTestRule.setContent { OutingResultContent(shown, onIntent = { sent += it }, onDone = {}) }

        composeTestRule.onNodeWithText("Guardar para Bicicleta").assertHasClickAction().performClick()
        composeTestRule.runOnIdle { assertEquals(listOf(OutingResultIntent.OnKeepLeftoverClick), sent) }

        shown = left.copy(leftover = LeftoverState.Kept("S/ 90", "S/ 1,500", "Bicicleta"))
        composeTestRule.onNodeWithText("Guardados. Llevas S/ 90 de S/ 1,500 para Bicicleta.").assertExists()
        composeTestRule.onNodeWithText("Guardar para Bicicleta").assertDoesNotExist()
    }

    private fun assertRowReads(mark: String, limit: String, value: String) {
        composeTestRule.onNode(hasContentDescription(mark) and hasText(limit) and hasText(value)).assertExists()
    }
}
