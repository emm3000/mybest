package com.emm.mybest.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val onboardingCompleted: Flow<Boolean>

    suspend fun updateOnboardingCompleted(completed: Boolean)
}
