package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.ui.components.wristband.WristbandEnd
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CutWristbandTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val worn = LiveOutingState(
        outingNumber = 1,
        dayLabel = "Viernes 6 de noviembre",
        isOverMoney = false,
        moneyLeftOrOver = Money(95_00),
        moneyLimitLabel = "S/ 120",
        drinkLimit = 3,
        drinksLeft = 2,
        wristbandEnd = WristbandEnd.TORN,
        returnTimeLabel = "2:00",
        advice = ReturnAdvice.TimeLeft("4 h"),
        drinkPriceLabel = "S/ 25",
        lastExpense = LastExpense("S/ 25", isDrink = true),
        askedAmount = null,
        otherAmount = null,
        isCutting = false,
    )
    private val intents = mutableListOf<PreOutingIntent>()
    private var outing by mutableStateOf(worn)
    private var fontScale by mutableFloatStateOf(1f)
    private var screenHeight by mutableStateOf(Dp.Unspecified)

    @Before
    fun showLiveOuting() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                LiveOutingContent(outing, intents::add, Modifier.height(screenHeight).clipToBounds())
            }
        }
    }

    @Test
    fun theArrivalButtonAsksToCut() {
        wristband().assertHasNoClickAction()

        composeTestRule.onNodeWithText("Ya llegué a casa").performClick()

        assertSent(PreOutingIntent.OnArrivedClick)
    }

    @Test
    fun withTalkBackTheCutIsOneActionWithNoDrag() {
        outing = worn.copy(isCutting = true)

        wristband().assert(hasClickLabel("Cortar")).performSemanticsAction(SemanticsActions.OnClick)

        assertSent(PreOutingIntent.OnWristbandCut)
    }

    @Test
    fun draggingPastTheMiddleAndLettingGoCuts() {
        outing = worn.copy(isCutting = true)

        wristband().performTouchInput { dragDown(heightShare = 0.6f) }

        assertSent(PreOutingIntent.OnWristbandCut)
    }

    @Test
    fun lettingGoBeforeTheMiddleKeepsTheWristband() {
        outing = worn.copy(isCutting = true)

        wristband().performTouchInput { dragDown(heightShare = 0.3f) }

        assertSent()
    }

    @Test
    fun notYetAndBackLeaveWithoutCutting() {
        outing = worn.copy(isCutting = true)

        composeTestRule.onNodeWithText("Todavía no").performClick()
        composeTestRule.waitForIdle()
        Espresso.pressBack()

        assertSent(PreOutingIntent.OnNotYetClick, PreOutingIntent.OnCutDismiss)
    }

    @Test
    fun onceTheWristbandIsCutNotYetIsTooLate() {
        outing = worn.copy(isCutting = true)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false

        wristband().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.onNodeWithText("Todavía no").performClick()
        composeTestRule.mainClock.autoAdvance = true

        assertSent(PreOutingIntent.OnWristbandCut)
    }

    @Test
    fun theButtonsAreWholeAndInSightWithALargeFontOnAShortScreen() {
        fontScale = 2f
        screenHeight = 640.dp
        composeTestRule.waitForIdle()

        listOf("Trago S/ 25", "Otro gasto", "Ya llegué a casa").forEach { label ->
            val button = composeTestRule.onNodeWithText(label)
            assertEquals(label, button.getUnclippedBoundsInRoot(), button.getBoundsInRoot())
        }
    }

    private fun wristband(): SemanticsNodeInteraction =
        composeTestRule.onNodeWithContentDescription("Hora de volver", substring = true)

    private fun TouchInjectionScope.dragDown(heightShare: Float) {
        down(percentOffset(x = 0.5f, y = 0.1f))
        moveBy(Offset(0f, viewConfiguration.touchSlop))
        repeat(10) { moveBy(Offset(0f, height * heightShare / 10)) }
        up()
    }

    private fun assertSent(vararg expected: PreOutingIntent) {
        composeTestRule.runOnIdle { assertEquals(expected.toList(), intents) }
    }

    private fun hasClickLabel(label: String) = SemanticsMatcher("click label is '$label'") { node ->
        node.config.getOrNull(SemanticsActions.OnClick)?.label == label
    }
}
