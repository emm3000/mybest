package com.emm.mybest.domain.outing

import kotlinx.datetime.LocalDate

interface NotificationDismissals {
    suspend fun dismiss(appDay: LocalDate)

    suspend fun isDismissed(appDay: LocalDate): Boolean

    suspend fun forget()
}
