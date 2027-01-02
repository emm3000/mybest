package com.emm.mybest.domain.usecase.capture

import com.emm.mybest.domain.models.CaptureAppOption
import com.emm.mybest.domain.models.CaptureOverview
import com.emm.mybest.domain.models.CaptureSummary
import com.emm.mybest.domain.models.CapturedNotification
import com.emm.mybest.domain.models.CapturedNotificationEntry
import com.emm.mybest.domain.models.InstalledApp
import com.emm.mybest.domain.repository.InstalledAppsRepository
import com.emm.mybest.domain.repository.NotificationCaptureRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ObserveCaptureOverviewUseCase(
    private val installedApps: InstalledAppsRepository,
    private val repository: NotificationCaptureRepository,
    private val ownPackageName: String,
) {

    operator fun invoke(): Flow<CaptureOverview> = flow {
        val installed = listInstalledApps()
        val capturable = installed.filter { it.packageName != ownPackageName }
        emitAll(
            combine(repository.observeSelectedApps(), repository.observeCaptured()) { selected, captured ->
                CaptureOverview(
                    apps = capturable.map { CaptureAppOption(it, it.packageName in selected) },
                    entries = captured.map { it.withAppLabel(installed) },
                    summary = CaptureSummary(selected.size),
                )
            },
        )
    }

    private suspend fun listInstalledApps(): List<InstalledApp> =
        try {
            installedApps.list()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            emptyList()
        }
}

private fun CapturedNotification.withAppLabel(apps: List<InstalledApp>) = CapturedNotificationEntry(
    notification = this,
    appLabel = apps.firstOrNull { it.packageName == packageName }?.label ?: packageName,
)
