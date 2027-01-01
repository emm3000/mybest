package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LiveOutingContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val nothingLogged = LiveOutingState(
        outingNumber = 1,
        dayLabel = "Viernes 6 de noviembre",
        isOverMoney = false,
        moneyLeftOrOver = Money(120_00),
        moneyLimitLabel = "S/ 120",
        drinkLimit = 3,
        drinksLeft = 3,
        returnTimeLabel = "2:00",
        advice = ReturnAdvice.TimeLeft("4 h"),
        lastDrinkPriceLabel = null,
        isAskingPrice = false,
    )
    private val intents = mutableListOf<PreOutingIntent>()
    private var outing by mutableStateOf(nothingLogged)

    @Before
    fun showLiveOuting() {
        composeTestRule.setContent { LiveOutingContent(outing, intents::add) }
    }

    @Test
    fun undoIsOfferedOnlyWithADrinkLogged() {
        composeTestRule.onNodeWithText("Deshacer").assertDoesNotExist()
        composeTestRule.onNodeWithText("Trago").assertHasClickAction()

        outing = nothingLogged.copy(moneyLeftOrOver = Money(95_00), drinksLeft = 2, lastDrinkPriceLabel = "S/ 25")

        composeTestRule.onNodeWithText("Trago S/ 25").assertHasClickAction()
        composeTestRule.onNodeWithText("Deshacer").performClick()
        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnUndoClick), intents) }
    }

    @Test
    fun aPriceIsChosenInThePanel() {
        composeTestRule.onNodeWithText("S/ 25").assertDoesNotExist()

        outing = nothingLogged.copy(isAskingPrice = true)
        composeTestRule.onNodeWithText("S/ 25").performClick()

        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnDrinkPriceClick(Money(25_00))), intents) }
    }

    @Test
    fun theWristbandReadsThatNoDrinksAreLeft() {
        outing = nothingLogged.copy(drinksLeft = 0)

        composeTestRule.onNodeWithContentDescription("No te quedan tragos. Hora de volver: 2:00.").assertExists()
    }
}
