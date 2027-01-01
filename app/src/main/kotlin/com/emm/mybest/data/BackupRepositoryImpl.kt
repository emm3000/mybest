package com.emm.mybest.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.data.backup.BackupMigration
import com.emm.mybest.data.backup.isBackupIntact
import com.emm.mybest.data.backup.migrateBackupCopy
import com.emm.mybest.data.backup.readBackupIdentityHash
import com.emm.mybest.data.backup.readLiveIdentityHash
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import com.emm.mybest.domain.repository.RestoreResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

class BackupRepositoryImpl(
    private val context: Context,
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
    private val moveFile: (File, File) -> Unit = ::moveAtomically,
) : BackupRepository {

    override suspend fun exportDatabase(targetUri: String): Result<ExportResult> = runCatching {
        withContext(dispatchers.io + NonCancellable) {
            ExportDocument(context.contentResolver, Uri.parse(targetUri)).fillFrom(::checkpointDatabaseFile)
        }
    }

    private fun checkpointDatabaseFile(): File {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val databaseFile = context.getDatabasePath(AppDatabase.DB_NAME)
        check(databaseFile.exists()) { "Database file not found" }
        return databaseFile
    }

    override suspend fun restoreDatabase(sourceUri: String): Result<RestoreResult> = runCatching {
        withContext(dispatchers.io) {
            val backupCopy = File.createTempFile("mybest-restore-", ".db", context.cacheDir)
            try {
                if (copySource(sourceUri, backupCopy)) restoreFrom(backupCopy) else RestoreResult.UnreadableFile
            } finally {
                backupCopy.delete()
                sqliteSideFilesOf(backupCopy).forEach(File::delete)
            }
        }
    }

    private fun copySource(sourceUri: String, target: File): Boolean {
        val source = openSource(sourceUri) ?: return false
        source.use { input -> FileOutputStream(target).use { output -> input.copyTo(output) } }
        return true
    }

    private fun openSource(sourceUri: String): InputStream? = try {
        context.contentResolver.openInputStream(Uri.parse(sourceUri))
    } catch (ignored: FileNotFoundException) {
        null
    } catch (ignored: SecurityException) {
        null
    }

    private fun restoreFrom(backupCopy: File): RestoreResult = when (readHeaderCheck(backupCopy)) {
        BackupHeaderCheck.NOT_SQLITE -> RestoreResult.UnreadableFile
        BackupHeaderCheck.OTHER_VERSION -> RestoreResult.OtherSchemaVersion
        BackupHeaderCheck.OLDER_VERSION -> restoreMigrated(backupCopy)
        BackupHeaderCheck.SAME_VERSION -> restoreMatchingIdentity(backupCopy)
    }

    private fun restoreMigrated(backupCopy: File): RestoreResult = when (migrateBackupCopy(context, backupCopy)) {
        BackupMigration.MIGRATED -> restoreMatchingIdentity(backupCopy)
        BackupMigration.CORRUPT -> RestoreResult.UnreadableFile
        BackupMigration.OTHER_SCHEMA -> RestoreResult.OtherSchemaVersion
    }

    private fun restoreMatchingIdentity(backupCopy: File): RestoreResult {
        if (!isBackupIntact(backupCopy)) return RestoreResult.UnreadableFile
        val backupHash = readBackupIdentityHash(backupCopy)
        if (backupHash == null || backupHash != readLiveIdentityHash(database)) {
            return RestoreResult.OtherSchemaVersion
        }
        return replaceDatabaseWith(backupCopy)
    }

    private fun readHeaderCheck(file: File): BackupHeaderCheck = FileInputStream(file).use { input ->
        val header = ByteArray(SQLITE_HEADER_LENGTH)
        checkBackupHeader(header, input.read(header), RESTORABLE_VERSIONS)
    }

    private fun replaceDatabaseWith(backupCopy: File): RestoreResult {
        val databaseFile = context.getDatabasePath(AppDatabase.DB_NAME)
        databaseFile.parentFile?.mkdirs()
        return replaceDatabaseFile(FileInputStream(backupCopy), databaseFile, moveFile, database::close)
    }
}

private class ExportDocument(private val resolver: ContentResolver, private val uri: Uri) {

    private val contentBeforeExport: DocumentContent = readContent()
    private var isOpenedForWriting = false

    suspend fun fillFrom(prepareSource: () -> File): ExportResult {
        if (contentBeforeExport == DocumentContent.PRESENT) return ExportResult.DESTINATION_HAS_CONTENT

        val failure = runCatching { write(prepareSource()) }.exceptionOrNull() ?: return ExportResult.EXPORTED
        if (contentBeforeExport == DocumentContent.UNKNOWN && !isOpenedForWriting) throw failure
        if (!deleteIfItWasEmpty()) return ExportResult.INCOMPLETE_FILE_LEFT
        throw failure
    }

    private suspend fun write(source: File) {
        val copiedBytes = resolver.openOutputStream(uri).use { output ->
            checkNotNull(output) { "Unable to open output stream for backup" }
            isOpenedForWriting = true
            runCatching { copyToDisk(source, output) }.onFailure { giveSpaceBack(output) }.getOrThrow()
        }
        val writtenBytes = awaitReportedBytes(copiedBytes) ?: return
        check(writtenBytes == copiedBytes) { "Backup has $writtenBytes of $copiedBytes bytes" }
    }

    private suspend fun awaitReportedBytes(expectedBytes: Long): Long? {
        repeat(LATE_SIZE_RETRIES) {
            val bytes = reportedBytes()
            if (bytes == null || bytes == expectedBytes) return bytes
            delay(LATE_SIZE_RETRY_MS)
        }
        return reportedBytes()
    }

    private fun copyToDisk(source: File, output: OutputStream): Long {
        val copiedBytes = FileInputStream(source).use { input -> input.copyTo(output) }
        flushToDisk(output)
        return copiedBytes
    }

    private fun flushToDisk(output: OutputStream) {
        val descriptor = (output as? FileOutputStream)?.fd ?: return
        try {
            Os.fsync(descriptor)
        } catch (failure: ErrnoException) {
            if (failure.errno != OsConstants.EINVAL) throw failure
        }
    }

    private fun giveSpaceBack(output: OutputStream) {
        if (contentBeforeExport != DocumentContent.NONE) return
        runCatching { (output as? FileOutputStream)?.channel?.truncate(0) }
    }

    private suspend fun deleteIfItWasEmpty(): Boolean {
        if (contentBeforeExport != DocumentContent.NONE) return false
        delay(PROVIDER_RECORDS_CLOSE_MS)
        return runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
    }

    private fun readContent(): DocumentContent {
        if ((reportedBytes() ?: 0) > 0) return DocumentContent.PRESENT
        val firstByte = runCatching { resolver.openInputStream(uri)?.use(InputStream::read) }.getOrNull()
        return when (firstByte) {
            null -> DocumentContent.UNKNOWN
            END_OF_STREAM -> DocumentContent.NONE
            else -> DocumentContent.PRESENT
        }
    }

    private fun reportedBytes(): Long? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { row ->
            if (row.moveToFirst() && !row.isNull(0)) row.getLong(0) else null
        }
    }.getOrNull()
}

private enum class DocumentContent { NONE, PRESENT, UNKNOWN }

internal enum class BackupHeaderCheck { SAME_VERSION, OLDER_VERSION, OTHER_VERSION, NOT_SQLITE }

internal fun checkBackupHeader(
    headerBytes: ByteArray,
    bytesRead: Int,
    restorableVersions: IntRange,
): BackupHeaderCheck {
    if (bytesRead < SQLITE_USER_VERSION_END || !hasSqlitePrefix(headerBytes)) return BackupHeaderCheck.NOT_SQLITE
    return when (readUserVersion(headerBytes)) {
        restorableVersions.last -> BackupHeaderCheck.SAME_VERSION
        in restorableVersions -> BackupHeaderCheck.OLDER_VERSION
        else -> BackupHeaderCheck.OTHER_VERSION
    }
}

private fun hasSqlitePrefix(headerBytes: ByteArray): Boolean =
    headerBytes.decodeToString(0, SQLITE_HEADER_PREFIX.length) == SQLITE_HEADER_PREFIX

private fun readUserVersion(headerBytes: ByteArray): Int =
    ByteBuffer.wrap(headerBytes, SQLITE_USER_VERSION_OFFSET, Int.SIZE_BYTES).int

private val RESTORABLE_VERSIONS = AppDatabase.V1_SCHEMA_VERSION..AppDatabase.SCHEMA_VERSION
private const val PROVIDER_RECORDS_CLOSE_MS = 1_000L
private const val LATE_SIZE_RETRIES = 20
private const val LATE_SIZE_RETRY_MS = 250L
private const val END_OF_STREAM = -1
private const val SQLITE_HEADER_LENGTH = 100
private const val SQLITE_HEADER_PREFIX = "SQLite format 3"
private const val SQLITE_USER_VERSION_OFFSET = 60
private const val SQLITE_USER_VERSION_END = SQLITE_USER_VERSION_OFFSET + Int.SIZE_BYTES
