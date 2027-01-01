package com.emm.mybest.data.outing

import android.content.Context
import android.content.SharedPreferences
import com.emm.mybest.core.coroutines.DefaultCoroutineDispatchers
import com.emm.mybest.data.outing.notification.NotificationDismissalsImpl
import com.emm.mybest.data.outing.reminder.ReturnReminderStatusesImpl
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ForgetFailureTest {

    private val fullDisk = mockk<Context> {
        every { getSharedPreferences(any(), any()) } returns mockk<SharedPreferences> {
            every { edit() } returns mockk<SharedPreferences.Editor> {
                every { clear() } returns this@mockk
                every { commit() } returns false
            }
        }
    }

    @Test
    fun `a dismissal that was not erased from the disk is a failure with its cause`() = runTest {
        val dismissals = NotificationDismissalsImpl(fullDisk, DefaultCoroutineDispatchers())

        val failure = runCatching { dismissals.forget() }.exceptionOrNull()

        assertEquals("The dismissal of the live notification could not be forgotten", failure?.message)
    }

    @Test
    fun `a reminder status that was not erased from the disk is a failure with its cause`() = runTest {
        val statuses = ReturnReminderStatusesImpl(fullDisk, DefaultCoroutineDispatchers())

        val failure = runCatching { statuses.forget() }.exceptionOrNull()

        assertEquals("The status of the return reminder could not be forgotten", failure?.message)
    }
}
