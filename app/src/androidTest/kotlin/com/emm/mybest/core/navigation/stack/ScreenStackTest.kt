package com.emm.mybest.core.navigation.stack

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import com.emm.mybest.core.navigation.Navigator
import com.emm.mybest.core.navigation.Screen
import com.emm.mybest.domain.usecase.home.HomeDestination
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val HOME = "home"
private const val CHECK_IN = "check-in"
private const val OUTING = "outing"
private const val MORE = "more"
private const val BETWEEN_QUICK_TAPS_MILLIS = 120L

class ScreenStackTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val tapped = mutableListOf<String>()
    private var homeDestination by mutableStateOf(HomeDestination.PAST_OUTINGS)
    private lateinit var navigator: Navigator

    @Before
    fun setUp() {
        composeRule.setContent {
            val backStack = rememberNavBackStack(Screen.Home)
            navigator = remember { Navigator(backStack) }
            ScreenStack(
                backStack = backStack,
                navigator = navigator,
                homeDestination = homeDestination,
                entryProvider = remember { tappableScreens() },
            )
        }
        waitPastADoubleTap()
        composeRule.mainClock.autoAdvance = false
    }

    private fun tappableScreens(): (NavKey) -> NavEntry<NavKey> = entryProvider {
        entry<Screen.Home> {
            if (homeDestination == HomeDestination.CHECK_IN) {
                Tappable(CHECK_IN) { homeDestination = HomeDestination.PAST_OUTINGS }
            } else {
                Tappable(HOME) { navigator.navigateFrom(Screen.Home, Screen.PreOuting) }
            }
        }
        entry<Screen.PreOuting> { Tappable(OUTING) {} }
        entry<Screen.More> { Tappable(MORE) { navigator.close(Screen.More) } }
    }

    @Composable
    private fun Tappable(name: String, onClick: () -> Unit) {
        Box(
            Modifier.fillMaxSize().clickable {
                tapped += name
                onClick()
            },
        )
    }

    private fun tap() = composeRule.onRoot().performTouchInput { click() }

    private fun tapTwiceQuickly() {
        tap()
        composeRule.mainClock.advanceTimeBy(BETWEEN_QUICK_TAPS_MILLIS)
        tap()
    }

    private fun waitPastADoubleTap() = composeRule.mainClock.advanceTimeBy(1_000)

    @Test
    fun the_second_of_two_quick_taps_does_nothing_on_the_screen_the_first_one_opened() {
        tapTwiceQuickly()
        assertEquals(listOf(HOME), tapped)

        waitPastADoubleTap()
        tap()
        assertEquals(listOf(HOME, OUTING), tapped)
    }

    @Test
    fun the_second_of_two_quick_taps_does_nothing_on_the_screen_the_first_one_went_back_to() {
        composeRule.runOnUiThread { navigator.navigate(Screen.More) }
        waitPastADoubleTap()

        tapTwiceQuickly()

        assertEquals(listOf(MORE), tapped)
    }

    @Test
    fun the_second_of_two_quick_taps_does_nothing_on_the_home_that_replaced_the_check_in() {
        composeRule.runOnUiThread { homeDestination = HomeDestination.CHECK_IN }
        waitPastADoubleTap()

        tapTwiceQuickly()

        assertEquals(listOf(CHECK_IN), tapped)
    }
}
