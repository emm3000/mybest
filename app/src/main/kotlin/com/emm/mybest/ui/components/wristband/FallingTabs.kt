package com.emm.mybest.ui.components.wristband

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class FallingTabs(private val scope: CoroutineScope, private var drinksLeft: Int) {

    private val tabs = mutableStateListOf<FallingTab>()

    val falling: List<FallingTab> get() = tabs

    fun showDrinksLeft(drinksLeft: Int) {
        val torn = drinksLeft until this.drinksLeft
        this.drinksLeft = drinksLeft
        tabs.removeAll { it.index < drinksLeft }
        torn.forEach(::drop)
    }

    private fun drop(index: Int) {
        val tab = FallingTab(index)
        tabs += tab
        scope.launch {
            tab.fall()
            tabs -= tab
        }
    }
}

@Composable
internal fun rememberFallingTabs(drinksLeft: Int): FallingTabs {
    val scope = rememberCoroutineScope()
    val tabs = remember { FallingTabs(scope, drinksLeft) }
    SideEffect { tabs.showDrinksLeft(drinksLeft) }
    return tabs
}
