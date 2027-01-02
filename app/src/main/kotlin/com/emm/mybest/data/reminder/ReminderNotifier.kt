package com.emm.mybest.data.reminder

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.emm.mybest.R
import com.emm.mybest.data.notification.notifyInItsOwnGroup
import com.emm.mybest.data.openAppIntent

class ReminderNotifier(private val context: Context) {

    fun show(notification: ReminderNotification) {
        val content = notification.content
        val reminder = NotificationCompat.Builder(context, notification.channelId)
            .setSmallIcon(R.drawable.ic_progress_monochrome)
            .setContentTitle(context.getString(content.titleRes))
            .setContentText(content.text.resolve(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(context.openAppIntent(content.action, notification.notificationId))
            .setAutoCancel(true)
        NotificationManagerCompat.from(context).notifyInItsOwnGroup(notification.notificationId, reminder)
    }
}
