package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.domain.outing.NotificationDismissals
import kotlinx.datetime.LocalDate

class DismissLiveNotificationUseCase(
    private val dismissals: NotificationDismissals,
    private val updateNotification: UpdateLiveNotificationUseCase,
) {

    suspend operator fun invoke(appDay: LocalDate) {
        dismissals.dismiss(appDay)
        updateNotification()
    }
}
