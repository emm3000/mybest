package com.emm.mybest.domain.reminder

import kotlinx.datetime.LocalDate

interface ReturnReminderStatuses {
    suspend fun of(appDay: LocalDate): ReturnReminderStatus?

    suspend fun save(appDay: LocalDate, status: ReturnReminderStatus)

    suspend fun forget()
}
