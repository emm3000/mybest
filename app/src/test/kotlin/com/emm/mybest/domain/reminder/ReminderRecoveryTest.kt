package com.emm.mybest.domain.reminder

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderRecoveryTest {

    private var hasSpace = true
    private var spaceChecks = 0
    private var starts = 0
    private val recovery = ReminderRecovery {
        spaceChecks++
        hasSpace
    }

    private fun TestScope.countStarts() {
        recovery.isRecoveringOnReturn.filter { it }.onEach { starts++ }.launchIn(backgroundScope)
        runCurrent()
    }

    private fun TestScope.returnToTheApp() {
        recovery.noticeReturn()
        runCurrent()
    }

    @Test
    fun `on a normal day coming back starts nothing and does not look at the disk`() = runTest {
        countStarts()

        returnToTheApp()

        assertEquals(0 to 0, starts to spaceChecks)
    }

    @Test
    fun `every return says whether a recovery starts`() = runTest {
        val answers = mutableListOf<Boolean>()
        recovery.isRecoveringOnReturn.onEach(answers::add).launchIn(backgroundScope)
        runCurrent()
        returnToTheApp()
        recovery.request()
        returnToTheApp()
        returnToTheApp()

        assertEquals(listOf(false, true, false), answers)
    }

    @Test
    fun `a requested recovery starts when the app comes back and only once`() = runTest {
        countStarts()
        recovery.request()
        runCurrent()
        assertEquals("before the app comes back", 0, starts)

        returnToTheApp()
        returnToTheApp()

        assertEquals(1, starts)
    }

    @Test
    fun `with the disk still full it waits for the next return with space`() = runTest {
        countStarts()
        recovery.request()
        hasSpace = false
        returnToTheApp()
        assertEquals("with the disk full", 0, starts)

        hasSpace = true
        returnToTheApp()

        assertEquals(1, starts)
    }

    @Test
    fun `a recovery that fails can be requested again`() = runTest {
        countStarts()
        recovery.request()
        returnToTheApp()
        recovery.request()

        returnToTheApp()

        assertEquals(2, starts)
    }
}
