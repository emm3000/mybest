package com.emm.mybest.ui.components.ticket

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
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

    private val restorationTester = StateRestorationTester(composeTestRule)
    private var ownedMoney by mutableStateOf(Money(12_000))
    private var ownedDrinks by mutableIntStateOf(3)
    private val reportedMoney = mutableListOf<Money>()
    private val drinksSteps = mutableListOf<Int>()
    private val returnTimeSteps = mutableListOf<Int>()

    @Before
    fun showTicket() {
        restorationTester.setContent {
            LimitsTicket(
                initialMoney = ownedMoney,
                drinks = ownedDrinks,
                returnTimeLabel = "2:00",
                color = WristbandColor.ORANGE,
                onMoneyChange = { money ->
                    ownedMoney = money
                    reportedMoney += money
                },
                onDrinksStep = { step ->
                    ownedDrinks += step
                    drinksSteps += step
                },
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
        setDialTo(254f)

        dial().assert(hasStateDescription("S/ 250"))
        composeTestRule.runOnIdle { assertEquals(listOf(Money(25_000)), reportedMoney) }
    }

    @Test
    fun theAmountSurvivesARecreation() {
        setDialTo(250f)

        restorationTester.emulateSavedInstanceStateRestore()

        dial().assert(hasStateDescription("S/ 250"))
    }

    @Test
    fun afterARecreationTheDialShowsTheAmountItIsGiven() {
        setDialTo(250f)
        composeTestRule.runOnIdle { ownedMoney = Money(9_000) }

        restorationTester.emulateSavedInstanceStateRestore()

        dial().assert(hasStateDescription("S/ 90"))
        composeTestRule.runOnIdle { assertEquals(Money(9_000), ownedMoney) }
    }

    @Test
    fun anAmountSetWhileTheDialSettlesStays() {
        composeTestRule.mainClock.autoAdvance = false
        dragPartOfANotch()
        repeat(FRAMES_INTO_SETTLING) { composeTestRule.mainClock.advanceTimeByFrame() }

        setDialTo(500f)
        composeTestRule.mainClock.autoAdvance = true

        dial().assert(hasStateDescription("S/ 500"))
        composeTestRule.runOnIdle { assertEquals(Money(50_000), ownedMoney) }
    }

    @Test
    fun eachStepButtonNamesItsFieldAndDirectionAndIsLargeEnough() {
        listOf(
            "Tragos, menos",
            "Tragos, más",
            "Hora de volver, más temprano",
            "Hora de volver, más tarde",
        ).forEach { description ->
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

    @Test
    fun aValueIsAnnouncedOnlyOnceItChanges() {
        val isAnnounced = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val isSilent = SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion)
        composeTestRule.onNodeWithText("3").assert(isSilent)
        composeTestRule.onNodeWithText("2:00").assert(isSilent)

        composeTestRule.onNodeWithContentDescription("Tragos, más").performClick()
        composeTestRule.onNodeWithText("4").assert(isAnnounced)
        composeTestRule.onNodeWithContentDescription("Tragos, menos").performClick()
        composeTestRule.onNodeWithText("3").assert(isAnnounced)

        composeTestRule.onNodeWithContentDescription("Hora de volver, más tarde").performClick()
        composeTestRule.onNodeWithText("2:00").assert(isSilent)
    }

    private fun dial() = composeTestRule.onNodeWithContentDescription("Gasto máximo")

    private fun setDialTo(soles: Float) {
        dial().performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(soles) }
    }

    private fun dragPartOfANotch() {
        dial().performTouchInput {
            down(center)
            moveBy(Offset(-viewConfiguration.touchSlop, 0f))
            moveBy(Offset(-NOTCH_WIDTH.toPx() * PART_OF_A_NOTCH, 0f))
            advanceEventTime(STILL_FINGER_MILLIS)
            up()
        }
    }
}

private const val FRAMES_INTO_SETTLING = 4
private const val PART_OF_A_NOTCH = 0.4f
private const val STILL_FINGER_MILLIS = 500L
