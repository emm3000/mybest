package com.emm.mybest.features.home.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.mybest.ui.theme.AtelierTheme
import org.junit.Rule
import org.junit.Test

class HomeScreenContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun diarioShowsWithoutTicketsUntilItsDataArrives() {
        composeTestRule.setContent {
            AtelierTheme {
                HomeScreenContent(
                    state = HomeState(isLoading = true),
                    callbacks = HomeCallbacks({}, {}, {}, {}, {}, {}),
                    onIntent = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Un día\na la vez.").assertIsDisplayed()
        composeTestRule.onNodeWithText("No tomo", useUnmergedTree = true).assertDoesNotExist()
    }
}
