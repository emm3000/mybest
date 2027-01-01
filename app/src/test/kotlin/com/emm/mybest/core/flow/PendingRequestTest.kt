package com.emm.mybest.core.flow

import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PendingRequestTest {

    private val request = PendingRequest<String>()
    private val served = mutableListOf<String>()

    private fun TestScope.startServing(): Job {
        val serving = backgroundScope.launch { request.serveEach(served::add) }
        runCurrent()
        return serving
    }

    @Test
    fun `a request made before anyone serves waits for the first who does`() = runTest {
        request.make("result")

        startServing()

        assertEquals(listOf("result"), served)
    }

    @Test
    fun `a request is served once, also when the one serving is replaced`() = runTest {
        startServing().cancel()
        request.make("result")

        startServing().cancel()
        startServing()

        assertEquals(listOf("result"), served)
    }

    @Test
    fun `the same request made again is served again`() = runTest {
        startServing()

        request.make("result")
        runCurrent()
        request.make("result")
        runCurrent()

        assertEquals(listOf("result", "result"), served)
    }

    @Test
    fun `of two requests made before anyone serves, only the last one counts`() = runTest {
        request.make("expense")
        request.make("cut")

        startServing()

        assertEquals(listOf("cut"), served)
    }

    @Test
    fun `a request dropped before anyone serves is never served`() = runTest {
        request.make("result")
        request.drop()

        startServing()

        assertEquals(emptyList<String>(), served)
    }
}
