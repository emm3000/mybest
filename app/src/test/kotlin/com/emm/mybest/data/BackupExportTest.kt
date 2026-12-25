package com.emm.mybest.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.domain.repository.BackupRepository.ExportResult
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

private const val NO_SPACE_LEFT = 28
private const val PICKED_URI = "content://documents/picked.db"
private val DATABASE_BYTES = ByteArray(12_288) { (it % 11).toByte() }
private val OLD_BACKUP_BYTES = ByteArray(20_480) { (it % 7).toByte() }

class BackupExportTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val resolver = mockk<ContentResolver>()
    private val pickedUri = mockk<Uri>()
    private lateinit var picked: File
    private lateinit var repository: BackupRepositoryImpl

    @Before
    fun setUp() {
        picked = folder.newFile("picked.db")
        val databaseFile = folder.newFile("my_best_db").apply { writeBytes(DATABASE_BYTES) }
        val context = mockk<Context> {
            every { getDatabasePath(AppDatabase.DB_NAME) } returns databaseFile
            every { contentResolver } returns resolver
        }
        mockkStatic(Uri::class, DocumentsContract::class, Os::class)
        every { Uri.parse(PICKED_URI) } returns pickedUri
        every { Os.fsync(any()) } just Runs
        every { DocumentsContract.deleteDocument(resolver, pickedUri) } answers { picked.delete() }
        every { resolver.query(pickedUri, any(), null, null, null) } answers { sizeRow(picked.length()) }
        every { resolver.openInputStream(pickedUri) } answers { picked.inputStream() }
        every { resolver.openOutputStream(pickedUri) } answers { FileOutputStream(picked) }
        repository = BackupRepositoryImpl(context, mockk(relaxed = true), SingleDispatcher(dispatcher))
    }

    @After
    fun tearDown() {
        unmockkStatic(Uri::class, DocumentsContract::class, Os::class)
    }

    @Test
    fun `an empty destination receives the whole database`() = runTest(dispatcher) {
        val result = repository.exportDatabase(PICKED_URI)

        assertEquals(ExportResult.EXPORTED, result.getOrThrow())
        assertArrayEquals(DATABASE_BYTES, picked.readBytes())
    }

    @Test
    fun `a destination with content is refused and keeps every byte`() = runTest(dispatcher) {
        picked.writeBytes(OLD_BACKUP_BYTES)

        val result = repository.exportDatabase(PICKED_URI)

        assertArrayEquals(OLD_BACKUP_BYTES, picked.readBytes())
        assertEquals(ExportResult.DESTINATION_HAS_CONTENT, result.getOrThrow())
    }

    @Test
    fun `a destination with a reported size is refused even when it cannot be read`() = runTest(dispatcher) {
        picked.writeBytes(OLD_BACKUP_BYTES)
        every { resolver.openInputStream(pickedUri) } throws FileNotFoundException("Not readable")

        val result = repository.exportDatabase(PICKED_URI)

        assertArrayEquals(OLD_BACKUP_BYTES, picked.readBytes())
        assertEquals(ExportResult.DESTINATION_HAS_CONTENT, result.getOrThrow())
    }

    @Test
    fun `an export whose provider reports no size succeeds`() = runTest(dispatcher) {
        every { resolver.query(pickedUri, any(), null, null, null) } answers { sizeRow(null) }

        assertEquals(ExportResult.EXPORTED, repository.exportDatabase(PICKED_URI).getOrThrow())
    }

    @Test
    fun `a write that fails midway deletes the file this export started`() = runTest(dispatcher) {
        every { resolver.openOutputStream(pickedUri) } answers { FullDiskStream(FileOutputStream(picked)) }

        val result = repository.exportDatabase(PICKED_URI)

        assertFalse("${picked.length()} bytes left behind", picked.exists())
        assertEquals("No space left on device", result.exceptionOrNull()?.message)
    }

    @Test
    fun `a cut file that cannot be deleted is reported as left behind`() = runTest(dispatcher) {
        every { resolver.openOutputStream(pickedUri) } answers { FullDiskStream(FileOutputStream(picked)) }
        every {
            DocumentsContract.deleteDocument(resolver, pickedUri)
        } throws UnsupportedOperationException("Delete not supported")

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals(Result.success(ExportResult.INCOMPLETE_FILE_LEFT), result)
    }

    @Test
    fun `a document that could not be seen empty before the export is never deleted`() = runTest(dispatcher) {
        every { resolver.query(pickedUri, any(), null, null, null) } returns null
        every { resolver.openInputStream(pickedUri) } throws FileNotFoundException("Not readable")
        every { resolver.openOutputStream(pickedUri) } answers { FullDiskStream(FileOutputStream(picked)) }

        val result = repository.exportDatabase(PICKED_URI)

        verify(exactly = 0) { DocumentsContract.deleteDocument(any(), any()) }
        assertEquals(Result.success(ExportResult.INCOMPLETE_FILE_LEFT), result)
    }

    @Test
    fun `a destination that never opened is not reported as an incomplete file`() = runTest(dispatcher) {
        picked.writeBytes(OLD_BACKUP_BYTES)
        makePickedUnreadable()
        every { resolver.openOutputStream(pickedUri) } throws FileNotFoundException("Provider unreachable")

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals("reported as $result", "Provider unreachable", result.exceptionOrNull()?.message)
        assertArrayEquals(OLD_BACKUP_BYTES, picked.readBytes())
    }

    @Test
    fun `an export with no database to copy never blames an unreadable destination`() = runTest(dispatcher) {
        picked.writeBytes(OLD_BACKUP_BYTES)
        makePickedUnreadable()
        File(folder.root, "my_best_db").delete()

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals("reported as $result", "Database file not found", result.exceptionOrNull()?.message)
        assertArrayEquals(OLD_BACKUP_BYTES, picked.readBytes())
    }

    @Test
    fun `a backup that never reaches the disk is a failure and deletes the file`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws IOException("fsync failed: No space left on device")

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals("fsync failed: No space left on device", result.exceptionOrNull()?.message)
        assertFalse(picked.exists())
    }

    @Test
    fun `a failed export gives its disk space back before the file is closed`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws IOException("fsync failed: No space left on device")
        every { DocumentsContract.deleteDocument(resolver, pickedUri) } returns false

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals("bytes left in the file", 0L, picked.length())
        assertEquals(Result.success(ExportResult.INCOMPLETE_FILE_LEFT), result)
    }

    @Test
    fun `a failed file is deleted once its provider had a second to record the close`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws IOException("fsync failed: No space left on device")

        launch { repository.exportDatabase(PICKED_URI) }

        testScheduler.advanceTimeBy(999)
        assertTrue("deleted while the provider was still recording the close", picked.exists())
        advanceUntilIdle()
        assertFalse(picked.exists())
    }

    @Test
    fun `a failed file is deleted even when the user leaves the screen`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws IOException("fsync failed: No space left on device")

        launch { repository.exportDatabase(PICKED_URI) }.cancel()
        advanceUntilIdle()

        assertFalse(picked.exists())
    }

    @Test
    fun `a provider that reports the full size late keeps the export`() = runTest(dispatcher) {
        val reportedSizes = ArrayDeque(listOf(0L, 0L, 0L, DATABASE_BYTES.size.toLong()))
        every { resolver.query(pickedUri, any(), null, null, null) } answers { sizeRow(reportedSizes.removeFirst()) }

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals(Result.success(ExportResult.EXPORTED), result)
        verify(exactly = 0) { DocumentsContract.deleteDocument(any(), any()) }
    }

    @Test
    fun `leaving the screen while the size is still late keeps the export`() = runTest(dispatcher) {
        val reportedSizes = ArrayDeque(listOf(0L, 0L, 0L, DATABASE_BYTES.size.toLong()))
        every { resolver.query(pickedUri, any(), null, null, null) } answers { sizeRow(reportedSizes.removeFirst()) }

        launch { repository.exportDatabase(PICKED_URI) }.cancel()
        advanceUntilIdle()

        assertArrayEquals(DATABASE_BYTES, picked.readBytes())
        verify(exactly = 0) { DocumentsContract.deleteDocument(any(), any()) }
    }

    @Test
    fun `a destination that cannot be flushed to disk still receives the export`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws errnoException(OsConstants.EINVAL)

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals(Result.success(ExportResult.EXPORTED), result)
        assertArrayEquals(DATABASE_BYTES, picked.readBytes())
    }

    @Test
    fun `any other flush error is a failure and deletes the file`() = runTest(dispatcher) {
        every { Os.fsync(any()) } throws errnoException(NO_SPACE_LEFT)

        val result = repository.exportDatabase(PICKED_URI)

        assertTrue("reported as $result", result.isFailure)
        assertFalse(picked.exists())
    }

    @Test
    fun `a written size that differs from the source is a failure and deletes the file`() = runTest(dispatcher) {
        every { resolver.openOutputStream(pickedUri) } answers { LosingStream(FileOutputStream(picked)) }

        val result = repository.exportDatabase(PICKED_URI)

        assertEquals("Backup has 6144 of 12288 bytes", result.exceptionOrNull()?.message)
        assertFalse(picked.exists())
    }

    private fun makePickedUnreadable() {
        every { resolver.query(pickedUri, any(), null, null, null) } throws SecurityException("Provider unreachable")
        every { resolver.openInputStream(pickedUri) } throws FileNotFoundException("Provider unreachable")
    }
}

private fun errnoException(errno: Int): ErrnoException {
    val exception = mockk<ErrnoException>(relaxed = true)
    ErrnoException::class.java.getField("errno").apply { isAccessible = true }.setInt(exception, errno)
    return exception
}

private fun sizeRow(bytes: Long?): Cursor = mockk(relaxUnitFun = true) {
    every { moveToFirst() } returns true
    every { isNull(0) } returns (bytes == null)
    every { getLong(0) } returns (bytes ?: 0L)
}

private class FullDiskStream(private val file: OutputStream) : OutputStream() {
    override fun write(byte: Int) = file.write(byte)

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        file.write(bytes, offset, length / 2)
        throw IOException("No space left on device")
    }

    override fun close() = file.close()
}

private class LosingStream(private val file: OutputStream) : OutputStream() {
    override fun write(byte: Int) = file.write(byte)

    override fun write(bytes: ByteArray, offset: Int, length: Int) = file.write(bytes, offset, length / 2)

    override fun close() = file.close()
}

private class SingleDispatcher(dispatcher: CoroutineDispatcher) : CoroutineDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
