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
    fun `the result of an outing cut over another screen of Diario goes back to Diario`() {
        navigator.navigate(Screen.AddWeight)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(listOf(Screen.Home), stackOf(Screen.Home))
    }
}
