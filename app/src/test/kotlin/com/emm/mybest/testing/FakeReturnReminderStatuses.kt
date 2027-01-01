package com.emm.mybest.testing

import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import kotlinx.datetime.LocalDate

class FakeReturnReminderStatuses : ReturnReminderStatuses {

    private val saved = mutableMapOf<LocalDate, ReturnReminderStatus>()

    override suspend fun of(appDay: LocalDate): ReturnReminderStatus? = saved[appDay]

    override suspend fun save(appDay: LocalDate, status: ReturnReminderStatus) {
        saved[appDay] = status
    }

    override suspend fun forget() = saved.clear()
}
