package com.emm.mybest.core.storage

import android.database.sqlite.SQLiteFullException
import android.os.Looper
import androidx.core.os.HandlerCompat
import androidx.work.Configuration
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

private const val REPORT_TIMEOUT_SECONDS = 5L

class WorkConfigurationTest {

    private val reported = LinkedBlockingQueue<Throwable>()
    private val diskFull = mockk<SQLiteFullException>(relaxed = true)
    private lateinit var configuration: Configuration

    @Before
    fun setUp() {
        mockkStatic(Looper::class, HandlerCompat::class)
        every { Looper.getMainLooper() } returns mockk()
        every { HandlerCompat.createAsync(any()) } returns mockk()
        configuration = workConfigurationReportingFailures { _, cause -> reported += cause }
    }

    @After
    fun tearDown() {
        unmockkStatic(Looper::class, HandlerCompat::class)
    }

    @Test
    fun `a start-up check that finds the disk full is reported`() {
        configuration.initializationExceptionHandler?.accept(diskFull)

        assertEquals(listOf<Throwable>(diskFull), reported.toList())
    }

    @Test
    fun `a task of WorkManager that finds the disk full is reported`() {
        configuration.taskExecutor.execute { throw diskFull }

        assertEquals(diskFull, reported.poll(REPORT_TIMEOUT_SECONDS, TimeUnit.SECONDS))
    }
}
