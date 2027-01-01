package com.emm.mybest.ui.components.ticket

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import com.emm.mybest.ui.theme.WristbandColor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LimitsTicketTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val reportedMoney = mutableListOf<Money>()
    private val drinksSteps = mutableListOf<Int>()
    private val returnTimeSteps = mutableListOf<Int>()

    @Before
    fun showTicket() {
        composeTestRule.setContent {
            LimitsTicket(
                initialMoney = Money(12_000),
                drinks = 3,
                returnTimeLabel = "2:00",
                color = WristbandColor.ORANGE,
                onMoneyChange = reportedMoney::add,
                onDrinksStep = drinksSteps::add,
                onReturnTimeStep = returnTimeSteps::add,
            )
        }
    }

    @Test
    fun theDialAnnouncesItsLabelAndAmount() {
        composeTestRule.onNodeWithContentDescription("Gasto máximo")
            .assert(hasStateDescription("S/ 120"))
            .assertRangeInfoEquals(ProgressBarRangeInfo(current = 120f, range = 10f..2_000f, steps = 198))
    }

    @Test
    fun theDialCanBeSetAsAProgressBar() {
        val dial = composeTestRule.onNodeWithContentDescription("Gasto máximo")

        dial.performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(254f) }

        dial.assert(hasStateDescription("S/ 250"))
        composeTestRule.runOnIdle { assertEquals(listOf(Money(12_000), Money(25_000)), reportedMoney) }
    }

    @Test
    fun eachStepButtonNamesItsFieldAndDirectionAndIsLargeEnough() {
        listOf("Tragos, menos", "Tragos, más", "Vuelvo a las, menos", "Vuelvo a las, más").forEach { description ->
            composeTestRule.onNodeWithContentDescription(description)
                .assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }

        composeTestRule.runOnIdle {
            assertEquals(listOf(-1, 1), drinksSteps)
            assertEquals(listOf(-1, 1), returnTimeSteps)
        }
    }
}
