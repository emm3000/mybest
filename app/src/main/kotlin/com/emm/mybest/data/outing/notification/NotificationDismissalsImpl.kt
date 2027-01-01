package com.emm.mybest.data.outing.notification

import android.content.Context
import android.content.SharedPreferences
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.domain.outing.NotificationDismissals
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

private const val FILE_NAME = "live_notification"
private const val KEY_DISMISSED_APP_DAY = "dismissed_app_day"

class NotificationDismissalsImpl(
    private val context: Context,
    private val dispatchers: CoroutineDispatchers,
) : NotificationDismissals {

    private val preferences: SharedPreferences by lazy { context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    override suspend fun dismiss(appDay: LocalDate) = withContext(dispatchers.io) {
        val isSaved = preferences.edit().putString(KEY_DISMISSED_APP_DAY, appDay.toString()).commit()
        check(isSaved) { "The dismissal of $appDay could not be written" }
    }

    override suspend fun isDismissed(appDay: LocalDate): Boolean = withContext(dispatchers.io) {
        preferences.getString(KEY_DISMISSED_APP_DAY, null) == appDay.toString()
    }

    override suspend fun forget() = withContext(dispatchers.io) {
        val isForgotten = preferences.edit().clear().commit()
        check(isForgotten) { "The dismissal of the live notification could not be forgotten" }
    }
}
