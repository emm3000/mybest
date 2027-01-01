package com.emm.mybest.data.outing.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.emm.mybest.MainActivity
import com.emm.mybest.R
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.navigation.ACTION_CUT_WRISTBAND
import com.emm.mybest.core.navigation.ACTION_DRINK_PRICE
import com.emm.mybest.core.navigation.ACTION_OTHER_EXPENSE
import com.emm.mybest.core.navigation.ACTION_PRE_OUTING
import com.emm.mybest.core.notification.LIVE_OUTING_CHANNEL_ID
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.LiveOutingNotifier

private const val LIVE_OUTING_NOTIFICATION_ID = 1005
private const val REPLACING_IMMUTABLE = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

class LiveOutingNotifierImpl(
    private val context: Context,
    private val appDayClock: AppDayClock,
    private val colorOf: (outingId: Long) -> Int,
) : LiveOutingNotifier {

    private val manager = NotificationManagerCompat.from(context)

    override fun show(outing: LiveOuting, hasDrinkFailed: Boolean) {
        manager.notify(LIVE_OUTING_NOTIFICATION_ID, notificationOf(outing, hasDrinkFailed))
    }

    override fun remove() {
        manager.cancel(LIVE_OUTING_NOTIFICATION_ID)
    }

    private fun notificationOf(outing: LiveOuting, hasDrinkFailed: Boolean): Notification {
        val content = outing.toNotificationContent(appDayClock)
        val color = colorOf(outing.id)
        return NotificationCompat.Builder(context, LIVE_OUTING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_progress_monochrome)
            .setColor(color)
            .setContentTitle(content.titleIn(context))
            .setContentText(content.textIn(context, hasDrinkFailed))
            .setShortCriticalText(content.moneyLeftLabel)
            .setStyle(spentBar(content, color))
            .countDownTo(content.returnAt.toEpochMilliseconds())
            .setTimeoutAfter(content.timeUntilRemoval.inWholeMilliseconds)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(ACTION_PRE_OUTING))
            .setDeleteIntent(broadcast(OutingNotificationReceiver.dismissIntent(context, outing.appDay)))
            .addAction(0, content.drinkLabelIn(context), drinkIntentOf(content))
            .addAction(0, context.getString(R.string.live_outing_other_expense), openApp(ACTION_OTHER_EXPENSE))
            .addAction(0, context.getString(R.string.live_notification_arrived), openApp(ACTION_CUT_WRISTBAND))
            .build()
    }

    private fun spentBar(content: LiveNotificationContent, color: Int): NotificationCompat.ProgressStyle {
        val limit = NotificationCompat.ProgressStyle.Segment(content.limitCents).setColor(color)
        return NotificationCompat.ProgressStyle()
            .setProgressSegments(listOf(limit))
            .setProgress(content.spentCents)
    }

    private fun NotificationCompat.Builder.countDownTo(epochMs: Long): NotificationCompat.Builder = setWhen(epochMs)
        .setShowWhen(true)
        .setUsesChronometer(true)
        .setChronometerCountDown(true)

    private fun drinkIntentOf(content: LiveNotificationContent): PendingIntent {
        if (content.drinkPriceLabel == null) return openApp(ACTION_DRINK_PRICE)
        return broadcast(OutingNotificationReceiver.logDrinkIntent(context))
    }

    private fun openApp(action: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(action)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, LIVE_OUTING_NOTIFICATION_ID, intent, REPLACING_IMMUTABLE)
    }

    private fun broadcast(intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, LIVE_OUTING_NOTIFICATION_ID, intent, REPLACING_IMMUTABLE)
}
