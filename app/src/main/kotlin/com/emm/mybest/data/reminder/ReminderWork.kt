package com.emm.mybest.data.reminder

import androidx.work.ListenableWorker
import com.emm.mybest.domain.reminder.ReminderHour
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

internal class ReminderWork(
    val name: String,
    val worker: Class<out ListenableWorker>,
    val hour: ReminderHour,
    private val tagText: String,
) {

    fun timeTag(timeZone: TimeZone): String = "reminder-time:$tagText@${timeZone.id}"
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

internal fun fridayReminderWork(time: LocalTime) = ReminderWork(
    PRE_OUTING_FRIDAY_WORK_NAME,
    PreOutingReminderWorker::class.java,
    ReminderHour.everyWeek(DayOfWeek.FRIDAY, time),
    "$time",
)

internal fun saturdayReminderWork(time: LocalTime) = ReminderWork(
    PRE_OUTING_SATURDAY_WORK_NAME,
    PreOutingReminderWorker::class.java,
    ReminderHour.everyWeek(DayOfWeek.SATURDAY, time),
    "$time",
)
