package com.emm.mybest.domain.repository

import com.emm.mybest.domain.models.InstalledApp

interface InstalledAppsRepository {
    /**
     * Returns the launcher apps sorted by label.
     */
    suspend fun list(): List<InstalledApp>
}
