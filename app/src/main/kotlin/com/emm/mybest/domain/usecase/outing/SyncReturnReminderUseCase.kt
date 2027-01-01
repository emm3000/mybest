package com.emm.mybest.domain.usecase.outing

class SyncReturnReminderUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val updateReminder: UpdateReturnReminderUseCase,
) {

    suspend operator fun invoke() {
        observeLiveOuting().collect { updateReminder() }
    }
}
