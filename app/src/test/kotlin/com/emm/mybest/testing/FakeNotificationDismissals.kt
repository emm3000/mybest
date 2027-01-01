package com.emm.mybest.testing

import com.emm.mybest.domain.outing.NotificationDismissals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDate

class FakeNotificationDismissals : NotificationDismissals {

    var hold: CompletableDeferred<Unit>? = null
    private val dismissed = mutableSetOf<LocalDate>()

    override suspend fun dismiss(appDay: LocalDate) {
        dismissed += appDay
    }

    override suspend fun isDismissed(appDay: LocalDate): Boolean {
        hold?.also { hold = null }?.await()
        return appDay in dismissed
    }

    override suspend fun forget() = dismissed.clear()
}
