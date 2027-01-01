package com.emm.mybest.features.home.presentation.checks

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.ui.theme.AtelierBackground
import kotlinx.datetime.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val GYM = CheckWeek(DailyCheckType.GYM, setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), canBeAnswered = true)
private val DIET = CheckWeek(DailyCheckType.DIET, setOf(DayOfWeek.MONDAY), canBeAnswered = true)
private val NO_ALCOHOL = CheckWeek(DailyCheckType.ALCOHOL, emptySet(), canBeAnswered = true)
private val ENGLISH = CheckWeek(DailyCheckType.ENGLISH, emptySet(), canBeAnswered = true)

class CheckTicketsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val toggled = mutableListOf<DailyCheckType>()
    private var fontScale by mutableStateOf(1f)

    private fun showTickets(vararg weeks: CheckWeek) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                CheckTickets(
                    weeks = weeks.toList(),
                    today = DayOfWeek.THURSDAY,
                    ground = AtelierBackground,
                    onToggle = { toggled += it },
                    modifier = Modifier.width(355.dp),
                )
            }
        }
    }

    private fun ticket(spoken: String) = composeTestRule.onNodeWithContentDescription(spoken)

    @Test
    fun aTicketSaysItsNameItsStateAndTheDaysDoneThisWeek() {
        showTickets(GYM, DIET, NO_ALCOHOL)

        ticket("Gym, 2 días esta semana").assertIsOn()
        ticket("Dieta, 1 día esta semana").assertIsOff()
        ticket("No tomo, 0 días esta semana").assertIsOff()
    }

    @Test
    fun oneTapAnswersTheTicketThatWasTapped() {
        showTickets(GYM, DIET, NO_ALCOHOL, ENGLISH)

        ticket("No tomo, 0 días esta semana").performClick()
        ticket("Inglés, 0 días esta semana").performClick()

        assertEquals(listOf(DailyCheckType.ALCOHOL, DailyCheckType.ENGLISH), toggled)
    }

    @Test
    fun noTomoIsOffAndSaysWhyAfterADrinkWhileTheOthersStayOn() {
        showTickets(GYM, DIET, NO_ALCOHOL.copy(canBeAnswered = false))

        ticket("No tomo, hoy ya anotaste un trago, 0 días esta semana").assertIsNotEnabled().performClick()
        ticket("Gym, 2 días esta semana").assertIsEnabled().assertHasClickAction()

        assertEquals(emptyList<DailyCheckType>(), toggled)
    }

    @Test
    fun theNamesOfFourTicketsFitAtEveryFontScale() {
        showTickets(GYM, DIET, NO_ALCOHOL, ENGLISH)

        listOf(1f, 1.3f, 2f).forEach { scale ->
            fontScale = scale
            listOf("Gym", "Dieta", "No tomo", "Inglés").forEach { name ->
                assertTrue("$name is cut at $scale", widthNeededBy(name) <= widthOf(name))
            }
        }
    }

    private fun nameNode(name: String) = composeTestRule.onNodeWithText(name, useUnmergedTree = true)

    private fun widthOf(name: String): Int = nameNode(name).fetchSemanticsNode().size.width

    private fun widthNeededBy(name: String): Float {
        val results = mutableListOf<TextLayoutResult>()
        nameNode(name).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single().multiParagraph.maxIntrinsicWidth
    }
}
