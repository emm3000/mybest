package com.emm.mybest.domain.usecase

import com.emm.mybest.domain.outing.NotificationDismissals
import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.testing.FakeNotificationDismissals
import com.emm.mybest.testing.FakeReturnReminderStatuses
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private const val BACKUP = "content://com.emm.mybest.backup/db"
private val FRIDAY = LocalDate(2026, 11, 6)

class RestoreDatabaseBackupUseCaseTest {

    private val backupRepository = mockk<BackupRepository>()
    private val statuses = FakeReturnReminderStatuses()
    private val dismissals = FakeNotificationDismissals()
    private val logged = mutableListOf<Throwable>()
    private val useCase = useCaseWith()

    private fun useCaseWith(
        statuses: ReturnReminderStatuses = this.statuses,
        dismissals: NotificationDismissals = this.dismissals,
    ) = RestoreDatabaseBackupUseCase(backupRepository, statuses, dismissals, logged::add)

    @Test
    fun `invoke delegates restore to repository with uri`() = runBlocking {
        val uri = "content://com.emm.mybest.backup/db"
        coEvery { backupRepository.restoreDatabase(uri) } returns Result.success(RestoreResult.RequiresRestart)

        val result = useCase(uri)

        coVerify(exactly = 1) { backupRepository.restoreDatabase(uri) }
        assertEquals(true, result.isSuccess)
        assertEquals(RestoreResult.RequiresRestart, result.getOrNull())
    }

    @Test
    fun `a backup that is not restored keeps the return reminder and the dismissal as they were`() = runBlocking {
        val notRestored = listOf(
            Result.success(RestoreResult.NotRestoredRequiresRestart),
            Result.success(RestoreResult.OtherSchemaVersion),
            Result.success(RestoreResult.UnreadableFile),
            Result.failure(IOException("No space left on device")),
        )
        statuses.save(FRIDAY, ReturnReminderStatus.SHOWN)
        dismissals.dismiss(FRIDAY)

        notRestored.forEach { result ->
            coEvery { backupRepository.restoreDatabase(BACKUP) } returns result
            useCase(BACKUP)

            assertEquals("$result", ReturnReminderStatus.SHOWN, statuses.of(FRIDAY))
            assertTrue("$result", dismissals.isDismissed(FRIDAY))
        }
    }

    @Test
    fun `a return reminder that cannot be forgotten is logged and the restore still asks for a restart`() = runBlocking {
        val cause = IOException("No space left on device")
        val unforgettable = object : ReturnReminderStatuses by statuses {
            override suspend fun forget() = throw cause
        }
        coEvery { backupRepository.restoreDatabase(BACKUP) } returns Result.success(RestoreResult.RequiresRestart)
        dismissals.dismiss(FRIDAY)

        val result = runCatching { useCaseWith(statuses = unforgettable)(BACKUP).getOrThrow() }

        assertEquals(Result.success(RestoreResult.RequiresRestart), result)
        assertEquals(listOf<Throwable>(cause), logged)
        assertFalse(dismissals.isDismissed(FRIDAY))
    }

    @Test
    fun `a dismissal that cannot be forgotten is logged and the restore still asks for a restart`() = runBlocking {
        val cause = IOException("No space left on device")
        val unforgettable = object : NotificationDismissals by dismissals {
            override suspend fun forget() = throw cause
        }
        coEvery { backupRepository.restoreDatabase(BACKUP) } returns Result.success(RestoreResult.RequiresRestart)
        statuses.save(FRIDAY, ReturnReminderStatus.SHOWN)

        val result = runCatching { useCaseWith(dismissals = unforgettable)(BACKUP).getOrThrow() }

        assertEquals(Result.success(RestoreResult.RequiresRestart), result)
        assertEquals(listOf<Throwable>(cause), logged)
        assertNull(statuses.of(FRIDAY))
    }
}
