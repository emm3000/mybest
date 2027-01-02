package com.emm.mybest.data.outing.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.emm.mybest.core.coroutines.APP_SCOPE_NAME
import com.emm.mybest.domain.usecase.outing.DismissLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.LogDrinkFromNotificationUseCase
import com.emm.mybest.domain.usecase.outing.UpdateLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.UpdateReturnReminderUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.qualifier.named

private const val ACTION_LOG_DRINK = "com.emm.mybest.ACTION_LOG_DRINK"
private const val ACTION_DISMISS = "com.emm.mybest.ACTION_DISMISS_LIVE_NOTIFICATION"
private const val ACTION_UPDATE_RETURN_REMINDER = "com.emm.mybest.ACTION_UPDATE_RETURN_REMINDER"
private const val EXTRA_APP_DAY = "app_day"

class OutingNotificationReceiver : BroadcastReceiver(), KoinComponent {

    private val appScope: CoroutineScope by inject(named(APP_SCOPE_NAME))
    private val logDrink: LogDrinkFromNotificationUseCase by inject()
    private val dismiss: DismissLiveNotificationUseCase by inject()
    private val updateLiveNotification: UpdateLiveNotificationUseCase by inject()
    private val updateReturnReminder: UpdateReturnReminderUseCase by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val broadcast = goAsync()
        appScope.launch {
            try {
                applyAction(intent)
            } finally {
                broadcast.finish()
            }
        }
    }

    private suspend fun applyAction(intent: Intent) {
        when (intent.action) {
            ACTION_LOG_DRINK -> logDrink()
            ACTION_UPDATE_RETURN_REMINDER -> updateReturnReminder()
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> updateBoth()
            ACTION_DISMISS -> intent.getStringExtra(EXTRA_APP_DAY)?.let { dismiss(LocalDate.parse(it)) }
        }
    }

    private suspend fun updateBoth() = supervisorScope {
        launch { updateLiveNotification() }
        launch { updateReturnReminder() }
    }

    companion object {
        fun logDrinkIntent(context: Context): Intent = intentOf(context, ACTION_LOG_DRINK)

        fun dismissIntent(context: Context, appDay: LocalDate): Intent =
            intentOf(context, ACTION_DISMISS).putExtra(EXTRA_APP_DAY, appDay.toString())

        fun updateReturnReminderIntent(context: Context): Intent = intentOf(context, ACTION_UPDATE_RETURN_REMINDER)

        private fun intentOf(context: Context, action: String): Intent =
            Intent(context, OutingNotificationReceiver::class.java)
                .setAction(action)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    }
}
