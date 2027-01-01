package com.emm.mybest.domain.usecase.outing

class SyncLiveNotificationUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val updateNotification: UpdateLiveNotificationUseCase,
) {

    suspend operator fun invoke() {
        observeLiveOuting().collect { updateNotification() }
    }
}
