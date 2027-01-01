package com.emm.mybest.data.outing.reminder

import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.coroutines.DefaultCoroutineDispatchers
import com.emm.mybest.domain.reminder.ReturnReminderStatus
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val FRIDAY = LocalDate(2026, 11, 6)
private val SATURDAY = LocalDate(2026, 11, 7)

class ReturnReminderStatusesImplTest {

    private fun newProcess() = ReturnReminderStatusesImpl(
        InstrumentationRegistry.getInstrumentation().targetContext,
        DefaultCoroutineDispatchers(),
    )

    @Test
    fun each_status_is_kept_for_its_own_app_day_only() = runBlocking {
        ReturnReminderStatus.entries.forEach { status ->
            newProcess().save(FRIDAY, status)

            assertEquals(listOf(status, null), listOf(FRIDAY, SATURDAY).map { newProcess().of(it) })
        }
    }

    @Test
    fun a_forgotten_status_is_gone_for_the_next_process() = runBlocking {
        newProcess().save(FRIDAY, ReturnReminderStatus.SHOWN)

        newProcess().forget()

        assertNull(newProcess().of(FRIDAY))
    }
}
