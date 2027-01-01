package com.emm.mybest.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.features.more.presentation.MoreDestination
import org.junit.Assert.assertEquals
import org.junit.Test

private val SCREENS_OF_MORE = listOf(
    Screen.WeeklySummary,
    Screen.History,
    Screen.AddWeight,
    Screen.Photos,
    Screen.Debts,
    Screen.PurchaseGoal,
    Screen.NotificationCapture,
    Screen.Settings,
)
private val LAUNCH_ACTIONS = listOf(
    ACTION_PRE_OUTING,
    ACTION_DRINK_PRICE,
    ACTION_OTHER_EXPENSE,
    ACTION_CUT_WRISTBAND,
    ACTION_CHECK_IN,
    ACTION_DEBTS,
    ACTION_ADD_WEIGHT,
    ACTION_ADD_PHOTO,
    ACTION_WEEKLY_SUMMARY,
)

class MoreNavigationTest {

    private val state = NavigationState(
        startRoute = Screen.Home,
        topLevelRoute = mutableStateOf(Screen.Home),
        backStacks = TOP_LEVEL_SCREENS.associateWith { NavBackStack<NavKey>(it) },
    )
    private val navigator = Navigator(state)

    @Test
    fun `each row of Más opens its screen and Back returns to Más`() {
        val visits = MoreDestination.entries.map { destination ->
            navigator.navigate(Screen.More)
            navigator.navigateFrom(Screen.More, destination.screen)
            val opened = shown()
            navigator.goBack()
            opened to shown()
        }

        assertEquals(SCREENS_OF_MORE.map { it to Screen.More }, visits)
    }

    @Test
    fun `a double tap on the back arrow of a screen of Más stays in Más`() {
        val endings = SCREENS_OF_MORE.map { screen ->
            openFromMore(screen)
            repeat(2) { navigator.close(screen) }
            shown()
        }

        assertEquals(SCREENS_OF_MORE.map { Screen.More }, endings)
    }

    @Test
    fun `of a row of Más and the Diario tab tapped quickly only the first counts, in both orders`() {
        navigator.navigate(Screen.More)
        navigator.navigateFrom(Screen.More, Screen.History)
        navigator.navigateFrom(Screen.More, Screen.Home)
        val rowFirst = shown()
        navigator.goBack()

        navigator.navigateFrom(Screen.More, Screen.Home)
        navigator.navigateFrom(Screen.More, Screen.History)

        assertEquals(Screen.History to Screen.Home, rowFirst to shown())
    }

    @Test
    fun `a link inside a screen of Más opens over it and Back returns to it`() {
        openFromMore(Screen.WeeklySummary)

        navigator.navigateFrom(Screen.WeeklySummary, Screen.Settings)
        assertEquals(listOf(Screen.More, Screen.WeeklySummary, Screen.Settings), stackShown())

        navigator.goBack()
        assertEquals(listOf(Screen.More, Screen.WeeklySummary), stackShown())
    }

    @Test
    fun `each launch action on top of Más opens its screen once and Back returns to Más`() {
        val stacks = LAUNCH_ACTIONS.map { action ->
            navigator.navigate(Screen.More)
            repeat(2) { launch(action, HomeDestination.DAILY_CHECKS) }
            stackShown().also { navigator.goBack() } to shown()
        }

        assertEquals(
            listOf(
                Screen.PreOuting,
                Screen.PreOuting,
                Screen.PreOuting,
                Screen.PreOuting,
                Screen.CheckIn,
                Screen.Debts,
                Screen.AddWeight,
                Screen.Photos,
                Screen.WeeklySummary,
            ).map { listOf(Screen.More, it) to Screen.More },
            stacks,
        )
    }

    @Test
    fun `a launch action for a screen of Más that is open below brings it to the front`() {
        openFromMore(Screen.WeeklySummary)
        navigator.navigateFrom(Screen.WeeklySummary, Screen.Debts)

        launch(ACTION_WEEKLY_SUMMARY, HomeDestination.DAILY_CHECKS)
        assertEquals(listOf(Screen.More, Screen.Debts, Screen.WeeklySummary), stackShown())

        navigator.goBack()
        assertEquals(listOf(Screen.More, Screen.Debts), stackShown())
    }

    @Test
    fun `on Sunday evening the launch action of Resumen stays on the one Diario shows`() {
        repeat(2) { launch(ACTION_WEEKLY_SUMMARY, HomeDestination.WEEKLY_SUMMARY) }

        assertEquals(listOf(Screen.Home), stackShown())
    }

    @Test
    fun `on Sunday evening the launch action of Resumen over the daily checks opens it once and Back returns`() {
        repeat(2) { launch(ACTION_WEEKLY_SUMMARY, HomeDestination.DAILY_CHECKS) }
        assertEquals(listOf(Screen.Home, Screen.WeeklySummary), stackShown())

        navigator.goBack()
        assertEquals(listOf(Screen.Home), stackShown())
    }

    private fun openFromMore(screen: Screen) {
        navigator.navigate(Screen.More)
        navigator.navigateFrom(Screen.More, screen)
    }

    private fun launch(action: String, homeDestination: HomeDestination) {
        LaunchActionRule.screenFor(action, homeDestination, navigator.isStartRouteShown)?.let(navigator::navigate)
    }

    private fun stackShown(): List<NavKey> = state.backStacks.getValue(state.topLevelRoute).toList()

    private fun shown(): NavKey = stackShown().last()
}
