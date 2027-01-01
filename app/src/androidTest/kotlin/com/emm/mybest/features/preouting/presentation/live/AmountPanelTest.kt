package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.ui.theme.WristbandColor
import org.junit.Rule
import org.junit.Test

private val TOO_SHORT_FOR_THE_PANEL = 240.dp

class AmountPanelTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aFieldOpenedAfterTheProcessDiedIsEmpty() {
        var shownOnStart: LiveOutingPrompt.OtherAmount? = asking(AskedAmount.OTHER_EXPENSE)
        lateinit var show: (LiveOutingPrompt.OtherAmount) -> Unit
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent {
            var shown by remember { mutableStateOf(shownOnStart) }
            show = { shown = it }
            AmountPanel(shown?.askedAmount, shown, WristbandColor.ORANGE, onIntent = {})
        }
        composeTestRule.onNodeWithText("Monto en soles").performTextInput("8.20")

        shownOnStart = null
        restoration.emulateSavedInstanceStateRestore()
        composeTestRule.runOnIdle { show(asking(AskedAmount.DRINK_PRICE)) }

        composeTestRule.onNodeWithText("Monto en soles").assert(hasTyped(""))
    }

    @Test
    fun aPanelScrolledToItsEndStaysThereWhenTheFieldOpens() {
        composeTestRule.setContent {
            var otherAmount by remember { mutableStateOf<LiveOutingPrompt.OtherAmount?>(null) }
            Box(Modifier.height(TOO_SHORT_FOR_THE_PANEL)) {
                AmountPanel(
                    askedAmount = AskedAmount.OTHER_EXPENSE,
                    otherAmount = otherAmount,
                    color = WristbandColor.ORANGE,
                    onIntent = { intent ->
                        val isAskingOther = intent == PreOutingIntent.OnOtherAmountClick
                        if (isAskingOther) otherAmount = asking(AskedAmount.OTHER_EXPENSE)
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("Cerrar").performScrollTo()
        composeTestRule.onNodeWithText("Otro monto").performClick()

        composeTestRule.onNodeWithText("Anotar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cerrar").assertIsDisplayed()
    }

    private fun asking(askedAmount: AskedAmount) = LiveOutingPrompt.OtherAmount(askedAmount, input = "")

    private fun hasTyped(input: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(input))
}
