package com.emm.mybest.core.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

private val RESULT = Screen.OutingResult(outingId = 7)

class NavigatorTest {

    private val backStack = mutableListOf<NavKey>(Screen.Home)
    private val navigator = Navigator(backStack)

    @Test
    fun `the result of an outing cut over the home goes back to the home`() {
        navigator.openFromHome(RESULT)
        assertEquals(listOf(Screen.Home, RESULT), backStack)

        navigator.goBack()

        assertEquals(listOf(Screen.Home) to true, backStack to navigator.isHomeShown)
    }

    @Test
    fun `the result of an outing cut over Historia goes back to the home and leaves no wristband behind`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(listOf(Screen.Home), backStack)
    }

    @Test
    fun `a screen already on top is not opened twice`() {
        navigator.navigate(Screen.PreOuting)

        navigator.navigate(Screen.PreOuting)

        assertEquals(listOf(Screen.Home, Screen.PreOuting), backStack)
    }

    @Test
    fun `the result of an outing cut over another screen goes back to the home`() {
        navigator.navigate(Screen.AddWeight)
        navigator.navigate(Screen.PreOuting)

        navigator.openFromHome(RESULT)
        navigator.goBack()

        assertEquals(listOf(Screen.Home), backStack)
    }

    @Test
    fun `the result of a check-in takes the place of its form, so Back goes where the form was opened`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        navigator.replace(Screen.CheckIn, RESULT)
        assertEquals(listOf(Screen.Home, Screen.More, Screen.History, RESULT), backStack)

        navigator.goBack()

        assertEquals(listOf(Screen.Home, Screen.More, Screen.History), backStack)
    }

    @Test
    fun `a check-in saved after its form was closed leaves the home in place and opens nothing`() {
        navigator.navigate(Screen.CheckIn)
        navigator.goBack()

        navigator.replace(Screen.CheckIn, RESULT)

        assertEquals(listOf(Screen.Home), backStack)
    }

    @Test
    fun `closing the form of a check-in twice over Historia stays in Historia`() {
        navigator.navigate(Screen.More)
        navigator.navigate(Screen.History)
        navigator.navigate(Screen.CheckIn)

        repeat(2) { navigator.close(Screen.CheckIn) }

        assertEquals(listOf(Screen.Home, Screen.More, Screen.History), backStack)
    }

    @Test
    fun `two quick taps on the goal of a result open Meta de compra once`() {
        navigator.openFromHome(RESULT)

        repeat(2) { navigator.navigateFrom(RESULT, Screen.PurchaseGoal) }
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), backStack)

        navigator.goBack()
        assertEquals(listOf(Screen.Home, RESULT), backStack)
    }

    @Test
    fun `of two quick taps on a result, closing it and its goal, only the first counts`() {
        navigator.openFromHome(RESULT)
        navigator.navigateFrom(RESULT, Screen.PurchaseGoal)
        navigator.close(RESULT)
        assertEquals(listOf(Screen.Home, RESULT, Screen.PurchaseGoal), backStack)

        navigator.openFromHome(RESULT)
        navigator.close(RESULT)
        navigator.navigateFrom(RESULT, Screen.PurchaseGoal)
        assertEquals(listOf(Screen.Home), backStack)
    }

    @Test
    fun `a screen opened again from above comes to the front once, and Back goes to where the user was`() {
        navigator.navigate(Screen.PreOuting)
        navigator.navigate(Screen.PurchaseGoal)

        navigator.navigate(Screen.PreOuting)
        assertEquals(listOf(Screen.Home, Screen.PurchaseGoal, Screen.PreOuting), backStack)

        navigator.goBack()
        assertEquals(listOf(Screen.Home, Screen.PurchaseGoal), backStack)
    }

    @Test
    fun `of two quick taps on two links of a screen only the first opens, in both orders`() {
        val opened = listOf(
            listOf(Screen.Debts, Screen.PurchaseGoal),
            listOf(Screen.PurchaseGoal, Screen.Debts),
        ).map { taps ->
            navigator.navigate(Screen.WeeklySummary)
            taps.forEach { navigator.navigateFrom(Screen.WeeklySummary, it) }
            backStack.toList().also { repeat(2) { navigator.goBack() } }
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

        assertEquals(listOf(Screen.Home, Screen.WeeklySummary), backStack)
    }

    @Test
    fun `Back on the home leaves the home in place`() {
        navigator.navigate(Screen.More)

        repeat(2) { navigator.goBack() }

        assertEquals(listOf(Screen.Home), backStack)
    }

    @Test
    fun `of two quick taps on a band and the main button only the first opens, in both orders`() {
        val opened = listOf(listOf(RESULT, Screen.PreOuting), listOf(Screen.PreOuting, RESULT)).map { taps ->
            taps.forEach { navigator.navigateFrom(Screen.Home, it) }
            backStack.toList().also { navigator.goBack() }
        }

        assertEquals(listOf(listOf(Screen.Home, RESULT), listOf(Screen.Home, Screen.PreOuting)), opened)
    }
}
