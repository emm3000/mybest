package com.emm.mybest.core.storage

import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import java.util.concurrent.Executor

class DiskFailureReportingExecutor(
    private val executor: Executor,
    private val reportDiskFailure: (SQLiteException) -> Unit,
) : Executor {

    override fun execute(command: Runnable) = executor.execute { runReportingDiskFailures(command) }

    private fun runReportingDiskFailures(command: Runnable) {
        try {
            command.run()
        } catch (diskFull: SQLiteFullException) {
            reportDiskFailure(diskFull)
        } catch (diskUnreadable: SQLiteDiskIOException) {
            reportDiskFailure(diskUnreadable)
        } catch (databaseNotOpened: SQLiteCantOpenDatabaseException) {
            reportDiskFailure(databaseNotOpened)
        }
    }
}
