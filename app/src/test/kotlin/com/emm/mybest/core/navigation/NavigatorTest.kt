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
        backStacks = listOf(Screen.Home, Screen.History).associateWith { NavBackStack<NavKey>(it) },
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
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(Screen.Home to true, state.topLevelRoute to navigator.isStartRouteShown)
        assertEquals(listOf(Screen.History), stackOf(Screen.History))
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
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        navigator.replace(Screen.CheckIn, RESULT)
        assertEquals(listOf(Screen.History, RESULT), stackOf(Screen.History))

        navigator.goBack()

        assertEquals(Screen.History, state.topLevelRoute)
        assertEquals(listOf(Screen.History), stackOf(Screen.History))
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
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        repeat(2) { navigator.ifShown(Screen.CheckIn) { goBack() } }

        assertEquals(Screen.History, state.topLevelRoute)
        assertEquals(listOf(Screen.History), stackOf(Screen.History))
    }

    @Test
    fun `two quick taps on the goal of a result open Meta de compra once`() {
        navigator.openFromHome(RESULT)

        repeat(2) { navigator.ifShown(RESULT) { navigate(Screen.PurchaseGoal) } }
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), stackOf(Screen.Home))

        navigator.goBack()
        assertEquals(listOf(Screen.Home, RESULT), stackOf(Screen.Home))
    }

    @Test
    fun `of two quick taps on a result, closing it and its goal, only the first counts`() {
        navigator.openFromHome(RESULT)
        navigator.ifShown(RESULT) { navigate(Screen.PurchaseGoal) }
        navigator.ifShown(RESULT) { goBack() }
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), stackOf(Screen.Home))

        navigator.openFromHome(RESULT)
        navigator.ifShown(RESULT) { goBack() }
        navigator.ifShown(RESULT) { navigate(Screen.PurchaseGoal) }
        assertEquals(listOf(Screen.Home), stackOf(Screen.Home))
    }
}
