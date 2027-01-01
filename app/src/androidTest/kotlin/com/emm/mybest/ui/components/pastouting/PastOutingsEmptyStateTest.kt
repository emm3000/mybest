package com.emm.mybest.ui.components.pastouting

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test

class PastOutingsEmptyStateTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun itReadsAsOneHeadingAndItsParagraph() {
        composeTestRule.setContent { PastOutingsEmptyState(nextOutingNumber = 1) }

        composeTestRule.onRoot().onChildren().assertCountEquals(2)
        composeTestRule.onNode(isHeading()).assertContentDescriptionEquals("Sal. Sin arrepentirte.")
        composeTestRule.onNodeWithText("Antes de salir te pones un límite", substring = true).assertExists()
    }
}
