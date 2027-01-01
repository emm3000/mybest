package com.emm.mybest.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabaseCorruptException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.data.withAppMigrations
import java.io.File

internal enum class BackupMigration { MIGRATED, CORRUPT, OTHER_SCHEMA }

internal fun migrateBackupCopy(
    context: Context,
    backupCopy: File,
    migrate: (Context, File) -> Unit = ::openWithMigrations,
): BackupMigration = try {
    migrate(context, backupCopy)
    BackupMigration.MIGRATED
} catch (ignored: SQLiteDatabaseCorruptException) {
    BackupMigration.CORRUPT
} catch (ignored: IllegalStateException) {
    BackupMigration.OTHER_SCHEMA
}

private fun openWithMigrations(context: Context, backupCopy: File) {
    checkNotNull(readBackupIdentityHash(backupCopy)) { "The backup copy was not created by Room" }
    val migrating = Room.databaseBuilder(context, AppDatabase::class.java, backupCopy.path)
        .withAppMigrations()
        .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
        .addCallback(refuseEmptyReplacementOfCorruptFile)
        .build()
    try {
        migrating.openHelper.writableDatabase
    } finally {
        migrating.close()
        openHelperLockOf(context, backupCopy).delete()
    }
}

private fun openHelperLockOf(context: Context, database: File): File = File(context.cacheDir, "${database.path}.lck")

private val refuseEmptyReplacementOfCorruptFile = object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        throw SQLiteDatabaseCorruptException("The open helper deleted a corrupt backup copy and created an empty one")
    }
}
