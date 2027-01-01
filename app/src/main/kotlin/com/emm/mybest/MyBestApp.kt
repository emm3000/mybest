package com.emm.mybest

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log
import androidx.annotation.StringRes
import androidx.work.Configuration
import com.emm.mybest.core.coroutines.APP_SCOPE_NAME
import com.emm.mybest.core.notification.CHECK_IN_REMINDER_CHANNEL_ID
import com.emm.mybest.core.notification.DEBT_REMINDER_CHANNEL_ID
import com.emm.mybest.core.notification.LIVE_OUTING_CHANNEL_ID
import com.emm.mybest.core.notification.PHOTO_REMINDER_CHANNEL_ID
import com.emm.mybest.core.notification.PRE_OUTING_REMINDER_CHANNEL_ID
import com.emm.mybest.core.notification.RETURN_REMINDER_CHANNEL_ID
import com.emm.mybest.core.notification.WEIGHT_REMINDER_CHANNEL_ID
import com.emm.mybest.core.storage.DiskFailureReportingExecutor
import com.emm.mybest.di.appModule
import com.emm.mybest.domain.usecase.outing.SyncLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.SyncReturnReminderUseCase
import com.emm.mybest.domain.usecase.reminder.SyncRemindersUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named

private const val TAG = "MyBestApp"

private data class ChannelSpec(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val isUrgent: Boolean = false,
)

private val CHANNEL_SPECS = listOf(
    ChannelSpec(
        WEIGHT_REMINDER_CHANNEL_ID,
        R.string.weight_reminder_channel_name,
        R.string.weight_reminder_channel_description,
    ),
    ChannelSpec(
        PRE_OUTING_REMINDER_CHANNEL_ID,
        R.string.pre_outing_reminder_channel_name,
        R.string.pre_outing_reminder_channel_description,
    ),
    ChannelSpec(
        CHECK_IN_REMINDER_CHANNEL_ID,
        R.string.check_in_reminder_channel_name,
        R.string.check_in_reminder_channel_description,
    ),
    ChannelSpec(
        PHOTO_REMINDER_CHANNEL_ID,
        R.string.photo_reminder_channel_name,
        R.string.photo_reminder_channel_description,
    ),
    ChannelSpec(
        DEBT_REMINDER_CHANNEL_ID,
        R.string.debt_reminder_channel_name,
        R.string.debt_reminder_channel_description,
    ),
    ChannelSpec(
        LIVE_OUTING_CHANNEL_ID,
        R.string.live_notification_channel_name,
        R.string.live_notification_channel_description,
    ),
    ChannelSpec(
        RETURN_REMINDER_CHANNEL_ID,
        R.string.return_reminder_channel_name,
        R.string.return_reminder_channel_description,
        isUrgent = true,
    ),
)

class MyBestApp : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setInitializationExceptionHandler { Log.e(TAG, "WorkManager failed its start-up check", it) }
            .setTaskExecutor(
                DiskFailureReportingExecutor(Dispatchers.Default.asExecutor()) {
                    Log.e(TAG, "WorkManager lost a task to a disk failure", it)
                },
            )
            .build()

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@MyBestApp)
            modules(appModule)
        }
        ensureNotificationChannels()
        startSyncs()
    }

    private fun ensureNotificationChannels() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        CHANNEL_SPECS.forEach { spec -> notificationManager.createNotificationChannel(createChannel(spec)) }
    }

    private fun createChannel(spec: ChannelSpec): NotificationChannel {
        val importance = if (spec.isUrgent) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
        return NotificationChannel(spec.id, getString(spec.nameRes), importance).apply {
            description = getString(spec.descriptionRes)
            enableVibration(spec.isUrgent)
        }
    }

    private fun startSyncs() {
        val appScope = get<CoroutineScope>(named(APP_SCOPE_NAME))
        appScope.launch { get<SyncRemindersUseCase>()() }
        appScope.launch { get<SyncLiveNotificationUseCase>()() }
        appScope.launch { get<SyncReturnReminderUseCase>()() }
    }
}
