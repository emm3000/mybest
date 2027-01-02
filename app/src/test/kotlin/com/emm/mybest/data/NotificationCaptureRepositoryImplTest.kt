package com.emm.mybest.data

import com.emm.mybest.data.entities.CaptureAppEntity
import com.emm.mybest.data.entities.CapturedNotificationEntity
import com.emm.mybest.data.entities.NotificationCaptureDao
import com.emm.mybest.domain.models.CaptureSummary
import com.emm.mybest.domain.models.CapturedNotification
import com.emm.mybest.domain.models.PostedNotification
import com.emm.mybest.domain.usecase.capture.CaptureNotificationUseCase
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

private const val YAPE = "com.bcp.innovacxion.yapeapp"
private const val MY_BEST = "com.emm.mybest.any_build"
private const val MY_BEST_KEY = "0|$MY_BEST|1005|null|10100"
private val POSTED_AT = Instant.fromEpochMilliseconds(1_000)

class NotificationCaptureRepositoryImplTest {

    private val dao = mockk<NotificationCaptureDao>(relaxUnitFun = true)
    private val repository = NotificationCaptureRepositoryImpl(dao, ownPackageName = MY_BEST)

    @Test
    fun `selecting an app stores it`() = runTest {
        repository.setAppSelected(YAPE, isSelected = true)

        coVerify { dao.insertApp(CaptureAppEntity(YAPE)) }
    }

    @Test
    fun `deselecting an app removes it`() = runTest {
        repository.setAppSelected(YAPE, isSelected = false)

        coVerify { dao.deleteApp(YAPE) }
    }

    @Test
    fun `observeSelectedApps emits the stored package names as a set`() = runTest {
        every { dao.observeAppPackageNames() } returns flowOf(listOf(YAPE, "com.interbank.plin"))

        assertEquals(setOf(YAPE, "com.interbank.plin"), repository.observeSelectedApps().first())
    }

    @Test
    fun `MyBest does not count as selected when an earlier version let the user select it`() = runTest {
        every { dao.observeAppPackageNames() } returns flowOf(listOf(MY_BEST, YAPE))

        assertEquals(setOf(YAPE), repository.observeSelectedApps().first())
    }

    @Test
    fun `capture is off when MyBest was the only app selected`() = runTest {
        every { dao.observeAppPackageNames() } returns flowOf(listOf(MY_BEST))

        assertEquals(CaptureSummary(selectedAppCount = 0), ObserveCaptureSummaryUseCase(repository)().first())
    }

    @Test
    fun `a notification of MyBest is not stored while MyBest is still selected`() = runTest {
        every { dao.observeAppPackageNames() } returns flowOf(listOf(MY_BEST, YAPE))
        coEvery { dao.findLatestByKey(any()) } returns null
        coEvery { dao.insertCaptured(any()) } returns 1

        CaptureNotificationUseCase(repository)(
            PostedNotification(MY_BEST, MY_BEST_KEY, "Te quedan S/ 75", "2 tragos.", POSTED_AT),
        )

        coVerify(exactly = 0) { dao.insertCaptured(any()) }
    }

    @Test
    fun `saveCaptured stores the title, the text and the key exactly as given`() = runTest {
        coEvery { dao.insertCaptured(any()) } returns 1

        repository.saveCaptured(
            PostedNotification(
                YAPE,
                "0|$YAPE|1|tag|10100",
                " Yape ",
                "Te yapearon S/ 25.00\n",
                Instant.fromEpochMilliseconds(1_000),
            ),
        )

        coVerify {
            dao.insertCaptured(
                CapturedNotificationEntity(
                    packageName = YAPE,
                    title = " Yape ",
                    text = "Te yapearon S/ 25.00\n",
                    postedAtEpochMs = 1_000,
                    notificationKey = "0|$YAPE|1|tag|10100",
                ),
            )
        }
    }

    @Test
    fun `latestCapturedWithKey maps the stored row to the domain model`() = runTest {
        val entity = CapturedNotificationEntity(7, YAPE, " Yape ", "Te yapearon S/ 25.00\n", 1_000, "k1")
        coEvery { dao.findLatestByKey("k1") } returns entity

        assertEquals(
            CapturedNotification(
                7,
                YAPE,
                " Yape ",
                "Te yapearon S/ 25.00\n",
                Instant.fromEpochMilliseconds(1_000),
                "k1",
            ),
            repository.latestCapturedWithKey("k1"),
        )
    }

    @Test
    fun `latestCapturedWithKey is null when the dao finds nothing`() = runTest {
        coEvery { dao.findLatestByKey("missing") } returns null

        assertNull(repository.latestCapturedWithKey("missing"))
    }
}
