package com.emm.mybest.data

import com.emm.mybest.data.entities.CaptureAppEntity
import com.emm.mybest.data.entities.CapturedNotificationEntity
import com.emm.mybest.data.entities.NotificationCaptureDao
import com.emm.mybest.data.mappers.toDomain
import com.emm.mybest.domain.models.CapturedNotification
import com.emm.mybest.domain.models.PostedNotification
import com.emm.mybest.domain.repository.NotificationCaptureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NotificationCaptureRepositoryImpl(
    private val notificationCaptureDao: NotificationCaptureDao,
    private val ownPackageName: String,
) : NotificationCaptureRepository {

    override fun observeSelectedApps(): Flow<Set<String>> =
        notificationCaptureDao.observeAppPackageNames().map { it.toSet() - ownPackageName }

    override suspend fun setAppSelected(packageName: String, isSelected: Boolean) {
        if (isSelected) {
            notificationCaptureDao.insertApp(CaptureAppEntity(packageName))
        } else {
            notificationCaptureDao.deleteApp(packageName)
        }
    }

    override suspend fun clearSelectedApps() {
        notificationCaptureDao.deleteAllApps()
    }

    override fun observeCaptured(): Flow<List<CapturedNotification>> =
        notificationCaptureDao.observeCaptured().map { list -> list.map { it.toDomain() } }

    override suspend fun saveCaptured(notification: PostedNotification) {
        notificationCaptureDao.insertCaptured(
            CapturedNotificationEntity(
                packageName = notification.packageName,
                title = notification.title,
                text = notification.text,
                postedAtEpochMs = notification.postedAt.toEpochMilliseconds(),
                notificationKey = notification.key,
            ),
        )
    }

    override suspend fun latestCapturedWithKey(key: String): CapturedNotification? =
        notificationCaptureDao.findLatestByKey(key)?.toDomain()

    override suspend fun deleteAllCaptured() {
        notificationCaptureDao.deleteAllCaptured()
    }
}
