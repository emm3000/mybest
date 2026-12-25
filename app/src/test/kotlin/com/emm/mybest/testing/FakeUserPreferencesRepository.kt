package com.emm.mybest.testing

import com.emm.mybest.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeUserPreferencesRepository(
    isOnboardingCompleted: Boolean = false,
) : UserPreferencesRepository {
    private val completed = MutableStateFlow(isOnboardingCompleted)

    override val onboardingCompleted: Flow<Boolean> = completed

    override suspend fun updateOnboardingCompleted(completed: Boolean) {
        this.completed.value = completed
    }
}
