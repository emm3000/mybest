package com.emm.mybest.data.outing.reminder

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.emm.mybest.R
import com.emm.mybest.core.navigation.ACTION_PRE_OUTING
import com.emm.mybest.core.notification.RETURN_REMINDER_CHANNEL_ID
import com.emm.mybest.data.notification.cancelWithItsGroup
import com.emm.mybest.data.notification.notifyInItsOwnGroup
import com.emm.mybest.data.openAppIntent
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.reminder.ReturnReminderNotifier

private const val RETURN_REMINDER_NOTIFICATION_ID = 1006

class ReturnReminderNotifierImpl(
    private val context: Context,
    private val colorOf: (outingId: Long) -> Int,
) : ReturnReminderNotifier {

    private val manager = NotificationManagerCompat.from(context)

    override fun show(outing: LiveOuting) {
        manager.notifyInItsOwnGroup(RETURN_REMINDER_NOTIFICATION_ID, reminderOf(outing))
    }

    override fun remove() {
        manager.cancelWithItsGroup(RETURN_REMINDER_NOTIFICATION_ID)
    }

    private fun reminderOf(outing: LiveOuting): NotificationCompat.Builder {
        val content = outing.toReturnReminderContent()
        return NotificationCompat.Builder(context, RETURN_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_progress_monochrome)
            .setColor(colorOf(outing.id))
            .setContentTitle(content.titleIn(context))
            .setContentText(content.textIn(context))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(context.openAppIntent(ACTION_PRE_OUTING, RETURN_REMINDER_NOTIFICATION_ID))
            .setAutoCancel(true)
    }

    private fun ReturnReminderContent.titleIn(context: Context): String {
        val titleRes = if (isReturnInTheHourOfOne) R.string.return_reminder_title_at_one else R.string.return_reminder_title
        return context.getString(titleRes, returnTimeLabel)
    }

    private fun ReturnReminderContent.textIn(context: Context): String {
        if (moneyLeftLabel == null) return context.getString(R.string.return_reminder_taxi)
        return context.getString(R.string.return_reminder_taxi_and_money, moneyLeftLabel)
    }
}
