package com.emm.mybest.core.storage

import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DiskFailureReportingExecutorTest {

    private val reported = mutableListOf<SQLiteException>()
    private val executor = DiskFailureReportingExecutor(Runnable::run) { reported += it }

    @Test
    fun `a task that finds the disk full is reported and does not end the process`() {
        val diskFull = mockk<SQLiteFullException>(relaxed = true)
        val diskUnreadable = mockk<SQLiteDiskIOException>(relaxed = true)
        val databaseNotOpened = mockk<SQLiteCantOpenDatabaseException>(relaxed = true)
        val diskFailures = listOf(diskFull, diskUnreadable, databaseNotOpened)

        val escaped = diskFailures.mapNotNull(::failureEscapingFrom)

        assertEquals(emptyList<Throwable>(), escaped)
        assertEquals(diskFailures, reported)
    }

    @Test
    fun `a failure that is not about the disk still escapes`() {
        val brokenRule = mockk<SQLiteConstraintException>(relaxed = true)

        assertSame(brokenRule, failureEscapingFrom(brokenRule))
        assertEquals(emptyList<SQLiteException>(), reported)
    }

    private fun failureEscapingFrom(failure: Exception): Throwable? =
        runCatching { executor.execute { throw failure } }.exceptionOrNull()
}
