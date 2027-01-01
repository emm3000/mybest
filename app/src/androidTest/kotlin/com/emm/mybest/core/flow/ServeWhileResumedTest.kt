package com.emm.mybest.core.flow

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ServeWhileResumedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val pendingRequest = object : PendingRequest<String>() {}
    private val served = mutableListOf<String>()

    @Test
    fun of_two_screens_only_the_one_in_front_serves_a_request() {
        val behind = composeRule.runOnUiThread { OwnerAt(Lifecycle.State.STARTED) }
        val inFront = composeRule.runOnUiThread { OwnerAt(Lifecycle.State.RESUMED) }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides behind) {
                ServeWhileResumed(pendingRequest) { served += "$it behind" }
            }
            CompositionLocalProvider(LocalLifecycleOwner provides inFront) {
                ServeWhileResumed(pendingRequest) { served += "$it in front" }
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread { pendingRequest.make("result") }
        composeRule.waitForIdle()

        assertEquals(listOf("result in front"), served)
    }

    @Test
    fun a_request_made_while_behind_is_served_on_coming_back() {
        val owner = composeRule.runOnUiThread { OwnerAt(Lifecycle.State.STARTED) }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ServeWhileResumed(pendingRequest) { served += it }
            }
        }
        composeRule.runOnUiThread { pendingRequest.make("result") }
        composeRule.waitForIdle()
        assertEquals(emptyList<String>(), served)

        composeRule.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        assertEquals(listOf("result"), served)
    }
}

private class OwnerAt(state: Lifecycle.State) : LifecycleOwner {
    override val lifecycle = LifecycleRegistry(this).apply { currentState = state }
}
