package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.domain.outing.NotificationDismissals
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

class DismissLiveNotificationUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val dismissals: NotificationDismissals,
    private val updateNotification: UpdateLiveNotificationUseCase,
) {

    suspend operator fun invoke(appDay: LocalDate) {
        val outing = observeLiveOuting().first()
        if (outing?.appDay == appDay) dismissals.dismiss(appDay)
        updateNotification()
    }
}
