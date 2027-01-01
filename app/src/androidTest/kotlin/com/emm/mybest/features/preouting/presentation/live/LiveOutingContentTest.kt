package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.ui.components.wristband.WristbandEnd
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
        wristbandEnd = WristbandEnd.CLEAN,
        returnTimeLabel = "2:00",
        advice = ReturnAdvice.TimeLeft("4 h"),
        drinkPriceLabel = null,
        lastExpense = null,
        askedAmount = null,
        otherAmount = null,
        isCutting = false,
    )
    private val oneDrinkLogged = nothingLogged.copy(
        moneyLeftOrOver = Money(95_00),
        drinksLeft = 2,
        wristbandEnd = WristbandEnd.TORN,
        drinkPriceLabel = "S/ 25",
        lastExpense = LastExpense("S/ 25", isDrink = true),
    )
    private val intents = mutableListOf<PreOutingIntent>()
    private var outing by mutableStateOf(nothingLogged)

    @Before
    fun showLiveOuting() {
        composeTestRule.setContent { LiveOutingContent(outing, intents::add) }
    }

    @Test
    fun undoIsOfferedOnlyWithAnExpenseLogged() {
        composeTestRule.onNodeWithText("Deshacer").assertDoesNotExist()
        composeTestRule.onNodeWithText("Trago").assertHasClickAction()

        outing = oneDrinkLogged

        composeTestRule.onNodeWithText("Trago S/ 25").assertHasClickAction()
        composeTestRule.onNodeWithText("Trago anotado, S/ 25").assertExists()
        composeTestRule.onNodeWithText("Deshacer").performClick()
        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnUndoClick), intents) }
    }

    @Test
    fun undoNamesAnotherExpense() {
        outing = oneDrinkLogged.copy(lastExpense = LastExpense("S/ 10", isDrink = false))

        composeTestRule.onNodeWithText("Gasto anotado, S/ 10").assertExists()
        composeTestRule.onNodeWithText("Trago S/ 25").assertExists()
    }

    @Test
    fun aLongClickOnTheDrinkOffersToChangeItsPrice() {
        outing = oneDrinkLogged

        composeTestRule.onNodeWithText("Trago S/ 25")
            .assert(hasLongClickLabel("Cambiar el precio del trago"))
            .performTouchInput { longClick() }

        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnDrinkLongClick), intents) }
    }

    @Test
    fun aPriceIsChosenInThePanel() {
        composeTestRule.onNodeWithText("S/ 25").assertDoesNotExist()

        outing = nothingLogged.copy(askedAmount = AskedAmount.DRINK_PRICE)
        composeTestRule.onNodeWithText("¿Cuánto cuesta el trago aquí?").assertExists()
        composeTestRule.onNodeWithText("S/ 25").performClick()

        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnAmountClick(Money(25_00))), intents) }
    }

    @Test
    fun theExpensePanelClosesWithoutChoosingAnAmount() {
        outing = nothingLogged.copy(askedAmount = AskedAmount.OTHER_EXPENSE)
        composeTestRule.onNodeWithText("¿Cuánto gastaste?").assertExists()
        composeTestRule.onNodeWithText("S/ 100").assertHasClickAction()

        composeTestRule.onNodeWithText("Cerrar").performClick()

        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnAmountCloseClick), intents) }
    }

    @Test
    fun anotherAmountIsAskedFromEitherPanel() {
        outing = nothingLogged.copy(askedAmount = AskedAmount.DRINK_PRICE)

        composeTestRule.onNodeWithText("Otro monto").performClick()

        composeTestRule.runOnIdle { assertEquals(listOf(PreOutingIntent.OnOtherAmountClick), intents) }
    }

    @Test
    fun theFieldCarriesItsLabelAndSendsWhatIsTyped() {
        outing = asking("")

        composeTestRule.onNodeWithText("Monto en soles").performTextInput("8,20")

        composeTestRule.runOnIdle { assertEquals(PreOutingIntent.OnOtherAmountChange("8,20"), intents.last()) }
    }

    @Test
    fun theButtonToLogIsOffUntilTheAmountCanBeLogged() {
        outing = asking("")
        composeTestRule.onNodeWithText("Anotar").assertIsNotEnabled()

        outing = asking("8.20")
        composeTestRule.onNodeWithText("Anotar").assertIsEnabled().performClick()

        composeTestRule.runOnIdle { assertEquals(PreOutingIntent.OnAmountClick(Money(8_20)), intents.last()) }
    }

    @Test
    fun theDoneOfTheKeyboardIsReported() {
        outing = asking("8.20")

        composeTestRule.onNodeWithText("Monto en soles").performImeAction()

        composeTestRule.runOnIdle { assertEquals(PreOutingIntent.OnOtherAmountKeyboardDone, intents.last()) }
    }

    @Test
    fun theWristbandReadsThatNoDrinksAreLeft() {
        outing = nothingLogged.copy(drinksLeft = 0, wristbandEnd = WristbandEnd.TORN)

        composeTestRule.onNodeWithContentDescription("No te quedan tragos. Hora de volver: 2:00.").assertExists()
    }

    @Test
    fun theWristbandStaysInPlaceWhileExpensesAreLogged() {
        val top = wristbandTop()

        listOf(
            oneDrinkLogged,
            oneDrinkLogged.copy(moneyLeftOrOver = Money(45_00), drinksLeft = 0, advice = ReturnAdvice.NoDrinksLeft),
            oneDrinkLogged.copy(
                moneyLeftOrOver = Money(5_00),
                isOverMoney = true,
                drinksLeft = 0,
                advice = ReturnAdvice.NoDrinksLeft,
                lastExpense = LastExpense("S/ 50", isDrink = false),
            ),
        ).forEach { logged ->
            outing = logged
            assertEquals(top, wristbandTop())
        }
    }

    private fun asking(input: String) = nothingLogged.copy(
        askedAmount = AskedAmount.OTHER_EXPENSE,
        otherAmount = LiveOutingPrompt.OtherAmount(AskedAmount.OTHER_EXPENSE, input),
    )

    private fun wristbandTop() =
        composeTestRule.onNodeWithContentDescription("Hora de volver", substring = true).getBoundsInRoot().top

    private fun hasLongClickLabel(label: String) = SemanticsMatcher("long click label is '$label'") { node ->
        node.config.getOrNull(SemanticsActions.OnLongClick)?.label == label
    }
}
