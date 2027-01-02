package com.emm.mybest.data.notification

import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

private const val SUMMARY_TAG = "group_summary"

internal fun NotificationManagerCompat.notifyInItsOwnGroup(id: Int, notification: NotificationCompat.Builder) {
    notification.setGroup("reminder_$id").setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
    notify(id, notification.build())
    notify(SUMMARY_TAG, id, notification.setGroupSummary(true).build())
}

internal fun NotificationManagerCompat.cancelWithItsGroup(id: Int) {
    cancel(id)
    cancel(SUMMARY_TAG, id)
}
