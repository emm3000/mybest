package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PreOutingContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val undecided = PreOutingDecisionState.Undecided(
        appDay = LocalDate(2026, 10, 23),
        outingNumber = 2,
        limits = Limits(Money(250_00), drinks = 5, returnTime = LocalTime(1, 30)),
        moneyLabel = "S/ 250",
        returnTimeLabel = "1:30",
        contextLine = ContextLine.GoalPrompt,
        canStayIn = true,
    )
    private val intents = mutableListOf<PreOutingIntent>()
    private var screenSize by mutableStateOf(SMALL_PHONE)
    private var fontScale by mutableFloatStateOf(1f)
    private var decision by mutableStateOf<PreOutingDecisionState>(PreOutingDecisionState.Loading)

    @Before
    fun showLoadingScreen() {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                PreOutingContent(decision, intents::add, Modifier.requiredSize(screenSize))
            }
        }
    }

    @Test
    fun theDialStartsAtTheLastLimitOnceItIsLoaded() {
        composeTestRule.onNodeWithContentDescription("Gasto máximo").assertDoesNotExist()

        decision = undecided

        composeTestRule.onNodeWithContentDescription("Gasto máximo").assert(hasStateDescription("S/ 250"))
        composeTestRule.runOnIdle { assertEquals(emptyList<PreOutingIntent>(), intents) }
    }

    @Test
    fun theDialStartsAgainOnTheNextAppDay() {
        decision = undecided
        composeTestRule.waitForIdle()

        decision = undecided.copy(
            appDay = LocalDate(2026, 10, 24),
            limits = undecided.limits.copy(money = Money(90_00)),
            moneyLabel = "S/ 90",
        )

        composeTestRule.onNodeWithContentDescription("Gasto máximo").assert(hasStateDescription("S/ 90"))
    }

    @Test
    fun onlyTheGoalPromptCanBeTapped() {
        decision = undecided
        composeTestRule.onNodeWithText("¿Para qué estás juntando?", substring = true).assertHasClickAction()

        decision = undecided.copy(contextLine = ContextLine.GoalShare("Zapatillas", percent = 56))

        composeTestRule.onNodeWithText("S/ 250 es el 56\u00A0% de Zapatillas.").assertHasNoClickAction()
    }

    @Test
    fun stayingHomeIsHiddenWhenItIsNotOffered() {
        decision = undecided
        composeTestRule.onNodeWithText("Hoy me quedo en casa").assertHasClickAction()

        decision = undecided.copy(canStayIn = false)

        composeTestRule.onNodeWithText("Hoy me quedo en casa").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ponerme la pulsera").assertHasClickAction()
    }

    @Test
    fun inLandscapeTheButtonsComeBelowTheLimitsInsteadOfOverThem() {
        screenSize = LANDSCAPE
        decision = undecided

        val stepper = composeTestRule.onNodeWithContentDescription("Tragos, menos").getUnclippedBoundsInRoot()
        val button = composeTestRule.onNodeWithText("Ponerme la pulsera").getUnclippedBoundsInRoot()

        assertTrue("stepper: $stepper, button: $button", button.top >= stepper.bottom)
    }

    @Test
    fun onASmallPhoneTheButtonsStayInSight() {
        decision = undecided

        assertButtonsAreInSight()
    }

    @Test
    fun onASmallPhoneWithALargerFontTheButtonsStayInSight() {
        fontScale = 1.15f
        decision = undecided

        assertButtonsAreInSight()
    }

    private fun assertButtonsAreInSight() {
        listOf("Ponerme la pulsera", "Hoy me quedo en casa").forEach { text ->
            val button = composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot()

            assertTrue("$text: $button", button.bottom <= screenSize.height)
        }
    }
}

private val SMALL_PHONE = DpSize(360.dp, 640.dp)
private val LANDSCAPE = DpSize(411.dp, 411.dp)
