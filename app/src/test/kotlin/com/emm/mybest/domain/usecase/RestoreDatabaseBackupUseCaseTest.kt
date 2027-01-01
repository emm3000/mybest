package com.emm.mybest.domain.usecase

import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.testing.FakeReturnReminderStatuses
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

private const val BACKUP = "content://com.emm.mybest.backup/db"
private val FRIDAY = LocalDate(2026, 11, 6)

class RestoreDatabaseBackupUseCaseTest {

    private val backupRepository = mockk<BackupRepository>()
    private val statuses = FakeReturnReminderStatuses()
    private val useCase = RestoreDatabaseBackupUseCase(backupRepository, statuses)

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
    fun `a backup that is not restored keeps the return reminder as it was`() = runBlocking {
        val notRestored = listOf(
            Result.success(RestoreResult.NotRestoredRequiresRestart),
            Result.success(RestoreResult.OtherSchemaVersion),
            Result.success(RestoreResult.UnreadableFile),
            Result.failure(IOException("No space left on device")),
        )
        statuses.save(FRIDAY, ReturnReminderStatus.SHOWN)

        notRestored.forEach { result ->
            coEvery { backupRepository.restoreDatabase(BACKUP) } returns result
            useCase(BACKUP)

            assertEquals("$result", ReturnReminderStatus.SHOWN, statuses.of(FRIDAY))
        }
    }
}
