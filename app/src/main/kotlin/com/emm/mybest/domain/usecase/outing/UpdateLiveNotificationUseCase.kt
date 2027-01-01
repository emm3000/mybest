package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.LiveOutingNotifier
import com.emm.mybest.domain.outing.NotificationDismissals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class UpdateLiveNotificationUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val dismissals: NotificationDismissals,
    private val notifier: LiveOutingNotifier,
) {
    private val oneAtATime = Mutex()
    private var outingWithFailedDrink: LiveOuting? = null

    suspend operator fun invoke() = oneAtATime.withLock {
        val outing = observeLiveOuting().first()
        if (outing != outingWithFailedDrink) outingWithFailedDrink = null
        show(outing)
    }

    suspend fun afterFailedDrink() = oneAtATime.withLock {
        val outing = observeLiveOuting().first()
        outingWithFailedDrink = outing
        show(outing)
    }

    private suspend fun show(outing: LiveOuting?) {
        if (outing == null || dismissals.isDismissed(outing.appDay)) return notifier.remove()
        notifier.show(outing, hasDrinkFailed = outingWithFailedDrink != null)
    }
}
