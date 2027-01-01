package com.emm.mybest.data.outing.reminder

import android.content.Context
import android.content.SharedPreferences
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

private const val FILE_NAME = "return_reminder"
private const val KEY_APP_DAY = "app_day"
private const val KEY_STATUS = "status"

class ReturnReminderStatusesImpl(
    private val context: Context,
    private val dispatchers: CoroutineDispatchers,
) : ReturnReminderStatuses {

    private val preferences: SharedPreferences by lazy { context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE) }

    override suspend fun of(appDay: LocalDate): ReturnReminderStatus? = withContext(dispatchers.io) {
        if (preferences.getString(KEY_APP_DAY, null) != appDay.toString()) return@withContext null
        preferences.getString(KEY_STATUS, null)?.let(ReturnReminderStatus::valueOf)
    }

    override suspend fun save(appDay: LocalDate, status: ReturnReminderStatus) = withContext(dispatchers.io) {
        val isSaved = preferences.edit()
            .putString(KEY_APP_DAY, appDay.toString())
            .putString(KEY_STATUS, status.name)
            .commit()
        check(isSaved) { "The return reminder of $appDay could not be saved as $status" }
    }

    override suspend fun forget() = withContext(dispatchers.io) {
        val isForgotten = preferences.edit().clear().commit()
        check(isForgotten) { "The status of the return reminder could not be forgotten" }
    }
}
