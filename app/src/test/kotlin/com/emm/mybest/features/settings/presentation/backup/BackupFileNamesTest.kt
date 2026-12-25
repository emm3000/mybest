package com.emm.mybest.features.settings.presentation.backup

import com.emm.mybest.testing.FixedClock
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class BackupFileNamesTest {

    @Test
    fun `the default export name carries the local date and time to the second`() {
        val fileNames = BackupFileNames(
            clock = FixedClock(Instant.parse("2026-10-24T03:04:05.678Z")),
            timeZone = TimeZone.of("America/Lima"),
        )

        assertEquals("mybest-backup-2026-10-23-220405.db", fileNames.newExportName())
    }
}
