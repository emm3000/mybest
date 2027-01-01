package com.emm.mybest.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.data.BackupRepositoryImpl
import com.emm.mybest.data.ONE_ROW_PER_CURRENT_TABLE
import com.emm.mybest.data.UnconfinedDispatchers
import com.emm.mybest.data.withAppMigrations
import com.emm.mybest.domain.repository.RestoreResult
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

private const val RESTORE_COPY_PREFIX = "mybest-restore-"
private const val SQLITE_HEADER_END = 100L
private const val CORRUPT_BYTES = 3996
private const val CORRUPT_BYTE = 0xFF.toByte()
private const val NO_OUTING_ANSWER = "no_outing_answer"
private const val WRITE_AFTER_REFUSAL = "INSERT INTO no_outing_answer VALUES ('2026-03-20')"
private const val VIEW_THAT_BREAKS_MIGRATION_11_12 = "CREATE VIEW note AS SELECT 'x' AS app_day"

class OlderBackupRestoreTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val liveFile: File = context.getDatabasePath(AppDatabase.DB_NAME)
    private val backupFile = File(context.cacheDir, "test-older-backup.db")

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Before
    @After
    fun deleteDatabaseFiles() {
        listOf(liveFile, backupFile).forEach { file ->
            listOf("", "-wal", "-shm", "-journal", ".lck").forEach { suffix -> File("${file.path}$suffix").delete() }
        }
    }

    @Test
    fun a_backup_of_every_version_since_v1_is_restored_with_every_row() {
        (AppDatabase.V1_SCHEMA_VERSION until AppDatabase.SCHEMA_VERSION).forEach { version ->
            deleteDatabaseFiles()
            val seeded = createBackup(version)

            val result = restoreInto(openLiveDatabase())
            val restored = openLiveDatabase().use { tableRowsOf(it.openHelper.readableDatabase) }

            assertEquals("version $version", RestoreResult.RequiresRestart, result.getOrThrow())
            assertTrue("version $version", seeded.values.all { it.size == 1 })
            assertEquals("version $version", seeded, restored.onlyColumnsOf(seeded))
            assertNoRestoreCopyIsLeft()
        }
    }

    @Test
    fun a_backup_from_before_v1_is_refused() {
        createBackup(AppDatabase.V1_SCHEMA_VERSION - 1)

        assertRefusedAndLiveDatabaseKept(RestoreResult.OtherSchemaVersion)
    }

    @Test
    fun a_backup_from_a_newer_app_is_refused() {
        createBackup(AppDatabase.SCHEMA_VERSION)
        editBackup { it.version = AppDatabase.SCHEMA_VERSION + 1 }

        assertRefusedAndLiveDatabaseKept(RestoreResult.OtherSchemaVersion)
    }

    @Test
    fun a_sqlite_file_of_another_app_at_any_older_version_is_refused() {
        (AppDatabase.V1_SCHEMA_VERSION until AppDatabase.SCHEMA_VERSION).forEach { version ->
            deleteDatabaseFiles()
            editBackup { foreign ->
                foreign.execSQL("CREATE TABLE t(x)")
                foreign.version = version
            }

            assertRefusedAndLiveDatabaseKept(RestoreResult.OtherSchemaVersion)
        }
    }

    @Test
    fun a_backup_whose_second_migration_fails_is_not_imported() {
        createBackup(AppDatabase.V1_SCHEMA_VERSION)
        editBackup { it.execSQL(VIEW_THAT_BREAKS_MIGRATION_11_12) }

        assertLiveDatabaseKept { result -> assertThrows(SQLiteException::class.java) { result.getOrThrow() } }
    }

    @Test
    fun a_corrupt_older_backup_is_unreadable_and_never_becomes_an_empty_database() {
        createBackup(AppDatabase.V1_SCHEMA_VERSION)
        RandomAccessFile(backupFile, "rw").use { file ->
            file.seek(SQLITE_HEADER_END)
            file.write(ByteArray(CORRUPT_BYTES) { CORRUPT_BYTE })
        }

        assertRefusedAndLiveDatabaseKept(RestoreResult.UnreadableFile)
    }

    @Test
    fun an_older_backup_with_a_damaged_table_is_unreadable() {
        (AppDatabase.V1_SCHEMA_VERSION until AppDatabase.SCHEMA_VERSION).forEach { version ->
            deleteDatabaseFiles()
            createBackup(version)
            backupFile.overwriteRootPageOf("outing")

            assertRefusedAndLiveDatabaseKept(RestoreResult.UnreadableFile)
        }
    }

    @Test
    fun an_older_backup_whose_index_disagrees_with_its_table_is_unreadable() {
        (AppDatabase.V1_SCHEMA_VERSION until AppDatabase.SCHEMA_VERSION).forEach { version ->
            deleteDatabaseFiles()
            createBackup(version)
            backupFile.alterIndexKey("index_outing_app_day", key = "app_day")

            assertRefusedAndLiveDatabaseKept(RestoreResult.UnreadableFile)
        }
    }

    @Test
    fun a_corrupt_page_found_by_a_migration_is_unreadable() {
        createBackup(AppDatabase.V1_SCHEMA_VERSION)
        backupFile.overwriteRootPageOf("captured_notification")

        assertRefusedAndLiveDatabaseKept(RestoreResult.UnreadableFile)
    }

    private fun assertRefusedAndLiveDatabaseKept(refusal: RestoreResult) =
        assertLiveDatabaseKept { result -> assertEquals(refusal, result.getOrThrow()) }

    private fun assertLiveDatabaseKept(assertOutcome: (Result<RestoreResult>) -> Unit) {
        val liveDatabase = openLiveDatabase()
        ONE_ROW_PER_CURRENT_TABLE.forEach { liveDatabase.openHelper.writableDatabase.execSQL(it) }
        val rowsBefore = tableRowsOf(liveDatabase.openHelper.readableDatabase)

        val result = restoreInto(liveDatabase)

        assertOutcome(result)
        assertNoRestoreCopyIsLeft()
        assertTrue(liveDatabase.isOpen)
        assertEquals(rowsBefore, tableRowsOf(liveDatabase.openHelper.readableDatabase))
        liveDatabase.openHelper.writableDatabase.execSQL(WRITE_AFTER_REFUSAL)
        liveDatabase.close()
        val reopened = openLiveDatabase().use { tableRowsOf(it.openHelper.readableDatabase) }
        assertEquals(rowsBefore - NO_OUTING_ANSWER, reopened - NO_OUTING_ANSWER)
        assertEquals(2, reopened.getValue(NO_OUTING_ANSWER).size)
    }

    private fun editBackup(edit: (SQLiteDatabase) -> Unit) =
        SQLiteDatabase.openOrCreateDatabase(backupFile, null).use(edit)

    private fun createBackup(version: Int): TableRows =
        helper.createDatabase(backupFile.path, version).use { backup ->
            insertOneRowPerTable(backup)
            tableRowsOf(backup)
        }

    private fun restoreInto(liveDatabase: AppDatabase): Result<RestoreResult> = runBlocking {
        val chosenBytes = backupFile.readBytes()
        val result = BackupRepositoryImpl(context, liveDatabase, UnconfinedDispatchers)
            .restoreDatabase(backupFile.toURI().toString())
        assertArrayEquals(chosenBytes, backupFile.readBytes())
        result
    }

    private fun assertNoRestoreCopyIsLeft() {
        val leftovers = context.cacheDir.walk().filter { it.name.startsWith(RESTORE_COPY_PREFIX) }.toList()
        assertEquals(emptyList<File>(), leftovers)
    }

    private fun openLiveDatabase(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DB_NAME)
            .withAppMigrations()
            .build()

    private fun <T> AppDatabase.use(block: (AppDatabase) -> T): T = try {
        block(this)
    } finally {
        close()
    }
}
