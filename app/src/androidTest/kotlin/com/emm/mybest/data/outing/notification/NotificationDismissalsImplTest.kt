package com.emm.mybest.data.outing.notification

import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.coroutines.DefaultCoroutineDispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private val FRIDAY = LocalDate(2026, 11, 6)
private val SATURDAY = LocalDate(2026, 11, 7)

class NotificationDismissalsImplTest {

    private fun newProcess() = NotificationDismissalsImpl(
        InstrumentationRegistry.getInstrumentation().targetContext,
        DefaultCoroutineDispatchers(),
    )

    @Test
    fun a_dismissal_is_kept_for_its_own_app_day_only() = runBlocking {
        newProcess().dismiss(FRIDAY)

        assertEquals(listOf(true, false), listOf(FRIDAY, SATURDAY).map { newProcess().isDismissed(it) })
    }

    @Test
    fun a_forgotten_dismissal_is_gone_for_the_next_process() = runBlocking {
        newProcess().dismiss(FRIDAY)

        newProcess().forget()

        assertFalse(newProcess().isDismissed(FRIDAY))
    }
}
