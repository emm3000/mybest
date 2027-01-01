package com.emm.mybest.data.backup

import android.content.Context
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class BackupMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val unusedFile = File(context.cacheDir, "unused.db")

    @Test
    fun a_full_disk_is_a_failure_and_never_blames_the_version_of_the_backup() {
        assertPropagates(SQLiteFullException("Simulated full disk"))
    }

    @Test
    fun a_disk_error_is_a_failure_and_never_blames_the_version_of_the_backup() {
        assertPropagates(SQLiteDiskIOException("Simulated disk error"))
    }

    @Test
    fun a_journal_that_cannot_be_created_is_a_failure_and_never_blames_the_version_of_the_backup() {
        assertPropagates(SQLiteCantOpenDatabaseException("Simulated journal failure"))
    }

    @Test
    fun a_locked_database_is_a_failure_and_never_blames_the_version_of_the_backup() {
        assertPropagates(SQLiteDatabaseLockedException("Simulated lock"))
    }

    @Test
    fun a_disk_error_hidden_by_a_failed_rollback_is_a_failure_and_never_blames_the_version_of_the_backup() {
        assertPropagates(SQLiteException("cannot rollback - no transaction is active (code 1 SQLITE_ERROR)"))
    }

    private fun assertPropagates(storageFailure: SQLiteException) {
        assertThrows(storageFailure::class.java) {
            migrateBackupCopy(context, unusedFile) { _, _ -> throw storageFailure }
        }
    }
}
