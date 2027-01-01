package com.emm.mybest.data.outing.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import com.emm.mybest.data.outing.notification.OutingNotificationReceiver
import com.emm.mybest.domain.reminder.ReturnAlarm
import kotlin.time.Instant

class ReturnAlarmImpl(private val context: Context) : ReturnAlarm {

    private val alarms = context.getSystemService(AlarmManager::class.java)

    private val updateReminder: PendingIntent
        get() = PendingIntent.getBroadcast(
            context,
            0,
            OutingNotificationReceiver.updateReturnReminderIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    override fun set(at: Instant) =
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), updateReminder)

    override fun cancel() = alarms.cancel(updateReminder)
}
