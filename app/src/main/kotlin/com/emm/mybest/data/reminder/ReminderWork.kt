package com.emm.mybest.data.reminder

import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.reminder.ReminderHour
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

internal class ReminderWork(
    val name: String,
    val worker: Class<out ListenableWorker>,
    val hour: ReminderHour,
    tagText: String,
) {

    private val tagPrefix = "reminder-time:$tagText@"

    fun timeTag(timeZone: TimeZone): String = "$tagPrefix${timeZone.id}"

    fun isAtSameHour(info: WorkInfo): Boolean = info.tags.any { tag -> tag.startsWith(tagPrefix) }
}

internal fun Setup.reminderWorks(): List<ReminderWork> = listOfNotNull(
    checkInReminderTime?.let(::checkInReminderWork),
    debtReminderTime?.let(::debtReminderWork),
    weighInWork(),
) + preOutingReminderTime?.let(::preOutingReminderWorks).orEmpty()

private fun Setup.weighInWork(): ReminderWork? {
    val day = weighInDay ?: return null
    val time = weighInReminderTime ?: return null
    return weighInReminderWork(day, time)
}

internal fun checkInReminderWork(time: LocalTime) = ReminderWork(
    CHECK_IN_REMINDER_WORK_NAME,
    CheckInReminderWorker::class.java,
    ReminderHour.everyDay(time),
    "$time",
)

internal fun debtReminderWork(time: LocalTime) = ReminderWork(
    DEBT_REMINDER_WORK_NAME,
    DebtReminderWorker::class.java,
    ReminderHour.everyDay(time),
    "$time",
)

internal fun weighInReminderWork(day: DayOfWeek, time: LocalTime) = ReminderWork(
    WEIGHT_REMINDER_WORK_NAME,
    WeightReminderWorker::class.java,
    ReminderHour.everyWeek(day, time),
    "$day $time",
)

internal fun preOutingReminderWorks(time: LocalTime) = listOf(fridayReminderWork(time), saturdayReminderWork(time))

private fun fridayReminderWork(time: LocalTime) = ReminderWork(
    PRE_OUTING_FRIDAY_WORK_NAME,
    PreOutingReminderWorker::class.java,
    ReminderHour.everyWeek(DayOfWeek.FRIDAY, time),
    "$time",
)

private fun saturdayReminderWork(time: LocalTime) = ReminderWork(
    PRE_OUTING_SATURDAY_WORK_NAME,
    PreOutingReminderWorker::class.java,
    ReminderHour.everyWeek(DayOfWeek.SATURDAY, time),
    "$time",
)
