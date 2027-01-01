package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mybest.domain.models.LimitKind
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
        marks = listOf(
            LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 150", isKept = false)),
            LimitMark(LimitKind.DRINKS, "3", RecordedValue("1", isKept = true)),
            LimitMark(LimitKind.RETURN_TIME, "2:00", recorded = null),
        ),
        costliestHour = null,
    )

    @Test
    fun eachMarkIsReadAsWordsTogetherWithItsLimit() {
        composeTestRule.setContent { OutingResultContent(result, onDone = {}) }

        assertRowReads("No cumplido", "Plata", "S/ 150 de S/ 120")
        assertRowReads("Cumplido", "Tragos", "1 de 3")
        assertRowReads("Sin dato", "Hora", "Sin marcar")
    }

    @Test
    fun theReturnLineInvitesUntilThereIsAReturn() {
        val returned = result.copy(headline = ResultHeadline.Over("S/ 30", daysToReturn = 1))

        composeTestRule.setContent { OutingResultContent(returned, onDone = {}) }

        composeTestRule.onNodeWithText("Volviste en 1 día.").assertExists()
        composeTestRule.onNodeWithText("Ya pasó.", substring = true).assertDoesNotExist()
    }

    @Test
    fun listoClosesTheResult() {
        var closed = 0
        composeTestRule.setContent { OutingResultContent(result, onDone = { closed++ }) }

        composeTestRule.onNodeWithText("Listo").assertHasClickAction().performClick()

        composeTestRule.runOnIdle { assertEquals(1, closed) }
    }

    private fun assertRowReads(mark: String, limit: String, value: String) {
        composeTestRule.onNode(hasContentDescription(mark) and hasText(limit) and hasText(value)).assertExists()
    }
}
