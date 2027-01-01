package com.emm.mybest.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

private val RESULT = Screen.OutingResult(outingId = 7)

class NavigatorTest {

    private val state = NavigationState(
        startRoute = Screen.Home,
        topLevelRoute = mutableStateOf(Screen.Home),
        backStacks = TOP_LEVEL_SCREENS.associateWith { NavBackStack<NavKey>(it) },
    )
    private val navigator = Navigator(state)

    private fun stackOf(route: NavKey): List<NavKey> = state.backStacks.getValue(route).toList()

    @Test
    fun `the result of an outing cut in Diario goes back to Diario`() {
        navigator.openFromHome(RESULT)
        assertEquals(listOf(Screen.Home, RESULT), stackOf(Screen.Home))

        navigator.goBack()

        assertEquals(Screen.Home to true, state.topLevelRoute to navigator.isStartRouteShown)
    }

    @Test
    fun `the result of an outing cut over Historia goes back to Diario and leaves no wristband behind`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(Screen.Home to true, state.topLevelRoute to navigator.isStartRouteShown)
        assertEquals(listOf(Screen.More), stackOf(Screen.More))
    }

    @Test
    fun `a screen already on top is not opened twice`() {
        navigator.navigate(Screen.PreOuting)

        navigator.navigate(Screen.PreOuting)

        assertEquals(listOf(Screen.Home, Screen.PreOuting), stackOf(Screen.Home))
    }

    @Test
    fun `the result of an outing cut over another screen of Diario goes back to Diario`() {
        navigator.navigate(Screen.AddWeight)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(listOf(Screen.Home), stackOf(Screen.Home))
    }

    @Test
    fun `the result of a check-in takes the place of its form, so Back goes where the form was opened`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        navigator.replace(Screen.CheckIn, RESULT)
        assertEquals(listOf(Screen.More, Screen.History, RESULT), stackOf(Screen.More))

        navigator.goBack()

        assertEquals(Screen.More, state.topLevelRoute)
        assertEquals(listOf(Screen.More, Screen.History), stackOf(Screen.More))
    }

    @Test
    fun `a check-in saved after its form was closed leaves Diario in place and opens nothing`() {
        navigator.navigate(Screen.CheckIn)
        navigator.goBack()

        navigator.replace(Screen.CheckIn, RESULT)

        assertEquals(listOf(Screen.Home), stackOf(Screen.Home))
    }

    @Test
    fun `closing the form of a check-in twice over Historia stays in Historia`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        repeat(2) { navigator.close(Screen.CheckIn) }

        assertEquals(Screen.More, state.topLevelRoute)
        assertEquals(listOf(Screen.More, Screen.History), stackOf(Screen.More))
    }

    @Test
    fun `two quick taps on the goal of a result open Meta de compra once`() {
        navigator.openFromHome(RESULT)

        repeat(2) { navigator.navigateFrom(RESULT, Screen.PurchaseGoal) }
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), stackOf(Screen.Home))

        navigator.goBack()
        assertEquals(listOf(Screen.Home, RESULT), stackOf(Screen.Home))
    }

    @Test
    fun `of two quick taps on a result, closing it and its goal, only the first counts`() {
        navigator.openFromHome(RESULT)
        navigator.navigateFrom(RESULT, Screen.PurchaseGoal)
        navigator.close(RESULT)
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), stackOf(Screen.Home))

        navigator.openFromHome(RESULT)
        navigator.close(RESULT)
        navigator.navigateFrom(RESULT, Screen.PurchaseGoal)
        assertEquals(listOf(Screen.Home), stackOf(Screen.Home))
    }

    @Test
    fun `a screen opened again from above comes to the front once, and Back goes to where the user was`() {
        navigator.navigate(Screen.PreOuting)
        navigator.navigate(Screen.PurchaseGoal)

        navigator.navigate(Screen.PreOuting)
        assertEquals(listOf(Screen.Home, Screen.PurchaseGoal, Screen.PreOuting), stackOf(Screen.Home))

        navigator.goBack()
        assertEquals(listOf(Screen.Home, Screen.PurchaseGoal), stackOf(Screen.Home))
    }

    @Test
    fun `of two quick taps on two links of a screen only the first opens, in both orders`() {
        val opened = listOf(
            listOf(Screen.Debts, Screen.PurchaseGoal),
            listOf(Screen.PurchaseGoal, Screen.Debts),
        ).map { taps ->
            navigator.navigate(Screen.WeeklySummary)
            taps.forEach { navigator.navigateFrom(Screen.WeeklySummary, it) }
            stackOf(Screen.Home).also { repeat(2) { navigator.goBack() } }
        }

        assertEquals(
            listOf(
                listOf(Screen.Home, Screen.WeeklySummary, Screen.Debts),
                listOf(Screen.Home, Screen.WeeklySummary, Screen.PurchaseGoal),
            ),
            opened,
        )
    }

    @Test
    fun `two quick taps on the back arrow close only the screen that was shown`() {
        navigator.navigate(Screen.WeeklySummary)
        navigator.navigate(Screen.Debts)

        repeat(2) { navigator.close(Screen.Debts) }

        assertEquals(listOf(Screen.Home, Screen.WeeklySummary), stackOf(Screen.Home))
    }
}
