package com.emm.mybest.features.settings.presentation.backup

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class BackupFileNames(
    private val clock: Clock,
    private val timeZone: TimeZone,
) {

    fun newExportName(): String {
        val timestamp = EXPORT_TIMESTAMP_FORMAT.format(clock.now().toLocalDateTime(timeZone))
        return "mybest-backup-$timestamp.db"
    }
}

private val EXPORT_TIMESTAMP_FORMAT = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char('-')
    hour()
    minute()
    second()
}
