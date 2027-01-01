package com.emm.mybest.core.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey

@Stable
class Navigator(private val backStack: MutableList<NavKey>) {

    var lastTransitionKind: NavTransitionKind by mutableStateOf(NavTransitionKind.Push)
        private set

    val isHomeShown: Boolean
        get() = backStack.size == 1

    fun navigate(route: NavKey) {
        if (backStack.last() == route) return
        lastTransitionKind = NavTransitionKind.Push
        backStack.remove(route)
        backStack.add(route)
    }

    fun openFromHome(route: NavKey) {
        lastTransitionKind = NavTransitionKind.Instant
        while (!isHomeShown) backStack.removeAt(backStack.lastIndex)
        backStack.add(route)
    }

    fun replace(shown: NavKey, route: NavKey) = ifShown(shown) {
        lastTransitionKind = NavTransitionKind.Instant
        backStack[backStack.lastIndex] = route
    }

    fun navigateFrom(shown: NavKey, route: NavKey) = ifShown(shown) { navigate(route) }

    fun close(shown: NavKey) = ifShown(shown) { goBack() }

    fun goBack() {
        if (isHomeShown) return
        lastTransitionKind = NavTransitionKind.Pop
        backStack.removeAt(backStack.lastIndex)
    }

    private fun ifShown(route: NavKey, act: () -> Unit) {
        if (backStack.last() == route) act()
    }
}
