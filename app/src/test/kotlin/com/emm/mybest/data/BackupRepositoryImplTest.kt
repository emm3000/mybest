package com.emm.mybest.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

private const val SCHEMA_VERSION = 12
private val RESTORABLE_VERSIONS = 10..SCHEMA_VERSION

class BackupRepositoryImplTest {

    @Test
    fun `checkBackupHeader accepts a header with the same schema version`() {
        val header = sqliteHeader(userVersion = SCHEMA_VERSION)

        val result = checkBackupHeader(header, header.size, RESTORABLE_VERSIONS)

        assertEquals(BackupHeaderCheck.SAME_VERSION, result)
    }

    @Test
    fun `checkBackupHeader recognizes every older restorable version`() {
        listOf(10, 11).forEach { version ->
            val header = sqliteHeader(userVersion = version)

            val result = checkBackupHeader(header, header.size, RESTORABLE_VERSIONS)

            assertEquals(BackupHeaderCheck.OLDER_VERSION, result)
        }
    }

    @Test
    fun `checkBackupHeader flags a header below the restorable versions`() {
        val header = sqliteHeader(userVersion = 9)

        val result = checkBackupHeader(header, header.size, RESTORABLE_VERSIONS)

        assertEquals(BackupHeaderCheck.OTHER_VERSION, result)
    }

    @Test
    fun `checkBackupHeader flags a header with a higher schema version`() {
        val header = sqliteHeader(userVersion = 13)

        val result = checkBackupHeader(header, header.size, RESTORABLE_VERSIONS)

        assertEquals(BackupHeaderCheck.OTHER_VERSION, result)
    }

    @Test
    fun `checkBackupHeader rejects a file truncated before the user version`() {
        val header = sqliteHeader(userVersion = SCHEMA_VERSION)

        val result = checkBackupHeader(header, bytesRead = 62, restorableVersions = RESTORABLE_VERSIONS)

        assertEquals(BackupHeaderCheck.NOT_SQLITE, result)
    }

    @Test
    fun `checkBackupHeader rejects a file that is not sqlite`() {
        val header = "not-a-sqlite-file".padEnd(100).toByteArray(Charsets.UTF_8)

        val result = checkBackupHeader(header, header.size, RESTORABLE_VERSIONS)

        assertEquals(BackupHeaderCheck.NOT_SQLITE, result)
    }

    private fun sqliteHeader(userVersion: Int): ByteArray =
        ByteBuffer.allocate(100)
            .put("SQLite format 3".toByteArray(Charsets.UTF_8))
            .putInt(60, userVersion)
            .array()
}
