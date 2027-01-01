package com.emm.mybest.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.emm.mybest.MainActivity

internal fun Context.openAppIntent(action: String, notificationId: Int): PendingIntent {
    val intent = Intent(this, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(
        this,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
