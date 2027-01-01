package com.emm.mybest.domain.usecase

import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.outing.FRIDAY
import com.emm.mybest.domain.usecase.outing.LIMITS
import com.emm.mybest.domain.usecase.outing.LiveNotificationFixture
import com.emm.mybest.testing.FakeReturnReminderStatuses
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveNotificationAfterRestoreTest {

    private val fixture = LiveNotificationFixture()

    @Test
    fun `an outing dismissed, restored and planned again the same night shows its notification`() = runTest {
        fixture.startProcess().dismiss(FRIDAY)
        assertNull(fixture.notifier.shown)

        restoreBackupFromBeforeTheOuting()
        fixture.outings.recordPlanned(FRIDAY, LIMITS)
        fixture.startProcess().syncIn(this)

        assertEquals(FRIDAY, fixture.notifier.shown?.appDay)
    }

    private suspend fun restoreBackupFromBeforeTheOuting() {
        val backups = mockk<BackupRepository>()
        coEvery { backups.restoreDatabase(any()) } returns Result.success(RestoreResult.RequiresRestart)
        val restore = RestoreDatabaseBackupUseCase(
            backups,
            FakeReturnReminderStatuses(),
            fixture.dismissals,
            logFailure = { throw it },
        )
        restore("content://backup")
        fixture.outings.replaceWith(emptyList())
    }
}
