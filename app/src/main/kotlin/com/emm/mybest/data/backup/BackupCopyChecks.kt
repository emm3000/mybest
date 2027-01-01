package com.emm.mybest.data.backup

import android.database.Cursor
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import com.emm.mybest.data.AppDatabase
import java.io.File

internal fun readLiveIdentityHash(database: AppDatabase): String? =
    database.openHelper.readableDatabase
        .query(IDENTITY_HASH_QUERY, arrayOf(ROOM_MASTER_ROW_ID))
        .use { it.firstStringOrNull() }

internal fun isBackupIntact(backupCopy: File): Boolean = try {
    openBackup(backupCopy).use { it.passesIntegrityCheck() }
} catch (ignored: SQLiteDatabaseCorruptException) {
    false
}

internal fun readBackupIdentityHash(backupCopy: File): String? =
    openBackup(backupCopy).use { it.readIdentityHash() }

private fun openBackup(backupCopy: File): SQLiteDatabase =
    SQLiteDatabase.openDatabase(backupCopy.path, null, BACKUP_OPEN_FLAGS, keepCorruptBackup)

private fun SQLiteDatabase.passesIntegrityCheck(): Boolean =
    rawQuery(INTEGRITY_CHECK_QUERY, null).use { it.firstStringOrNull() == INTEGRITY_CHECK_PASSED }

private fun SQLiteDatabase.readIdentityHash(): String? {
    if (!hasRoomMasterTable()) return null
    return rawQuery(IDENTITY_HASH_QUERY, arrayOf(ROOM_MASTER_ROW_ID)).use { it.firstStringOrNull() }
}

private fun SQLiteDatabase.hasRoomMasterTable(): Boolean =
    rawQuery(ROOM_MASTER_TABLE_QUERY, null).use { it.moveToFirst() }

private fun Cursor.firstStringOrNull(): String? = if (moveToFirst()) getString(0) else null

private val keepCorruptBackup = DatabaseErrorHandler { }

private const val INTEGRITY_CHECK_QUERY = "PRAGMA integrity_check(1)"
private const val INTEGRITY_CHECK_PASSED = "ok"
private const val ROOM_MASTER_ROW_ID = "42"
private const val IDENTITY_HASH_QUERY = "SELECT identity_hash FROM room_master_table WHERE id = ?"
private const val ROOM_MASTER_TABLE_QUERY =
    "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'room_master_table'"
private const val BACKUP_OPEN_FLAGS = SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS
