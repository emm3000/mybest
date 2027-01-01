package com.emm.mybest.data.outing.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.data.reminder.awaitActiveNotifications
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val LIVE_OUTING_NOTIFICATION_ID = 1005
private val LIMA = TimeZone.of("America/Lima")
private val TONIGHT: LocalDate = AppDayClock(Clock.System) { LIMA }.today()
private val TONIGHT_AT_21_00: Instant = LocalDateTime(TONIGHT, LocalTime(21, 0)).toInstant(LIMA)
private val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = TONIGHT_AT_21_00)
private val TAXI = OutingExpense(Money(115_00), isDrink = false, loggedAt = TONIGHT_AT_21_00)

class LiveOutingNotifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val system = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        system.cancelAll()
    }

    @After
    fun tearDown() = system.cancelAll()

    private fun notifierAt(now: Instant) = LiveOutingNotifierImpl(context, AppDayClock(StoppedClock(now)) { LIMA }) {
        Color.GREEN
    }

    private fun outingWith(vararg logged: OutingExpense) = LiveOuting(
        id = 1,
        appDay = TONIGHT,
        limits = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0)),
        expenses = logged.toList(),
    )

    private suspend fun shownAfter(
        outing: LiveOuting,
        now: Instant = TONIGHT_AT_21_00,
        hasDrinkFailed: Boolean = false,
    ): Notification {
        notifierAt(now).show(outing, hasDrinkFailed)
        return system.awaitActiveNotifications { it.any(::isLiveOuting) }.first(::isLiveOuting).notification
    }

    private fun isLiveOuting(posted: StatusBarNotification): Boolean = posted.id == LIVE_OUTING_NOTIFICATION_ID

    private fun Notification.words(): List<String> =
        listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT).map { extras.getCharSequence(it).toString() } +
            actions.map { it.title.toString() }

    @Test
    fun before_the_first_drink_it_shows_all_that_is_left_and_no_price() = runBlocking {
        val words = shownAfter(outingWith()).words()

        assertEquals(
            listOf("Te quedan S/ 100", "3 tragos. Tu hora de volver: 2:00.", "Trago", "Otro gasto", "Ya llegué"),
            words,
        )
    }

    @Test
    fun over_the_limit_it_shows_the_excess_and_the_price_of_the_last_drink() = runBlocking {
        val words = shownAfter(outingWith(DRINK, DRINK, DRINK, TAXI)).words()

        assertEquals(
            listOf("Te pasaste S/ 90", "Sin tragos. Tu hora de volver: 2:00.", "Trago S/ 25", "Otro gasto", "Ya llegué"),
            words,
        )
    }

    @Test
    fun after_a_drink_that_could_not_be_written_it_says_so_and_offers_it_again() = runBlocking {
        val words = shownAfter(outingWith(DRINK), hasDrinkFailed = true).words()

        assertEquals(
            listOf("Te quedan S/ 75", "No se anotó el trago. Intenta de nuevo.", "Trago S/ 25", "Otro gasto", "Ya llegué"),
            words,
        )
    }

    @Test
    fun it_stays_until_05_00_and_counts_down_to_the_return_time() = runBlocking {
        val notification = shownAfter(outingWith(), now = TONIGHT_AT_21_00 + 7.hours + 50.minutes)

        assertEquals(10.minutes, notification.timeoutAfter.milliseconds)
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals((TONIGHT_AT_21_00 + 5.hours).toEpochMilliseconds(), notification.`when`)
    }

    @Test
    fun the_system_removes_it_at_05_00_by_itself() = runBlocking {
        shownAfter(outingWith(), now = TONIGHT_AT_21_00 + 8.hours - 2.seconds)

        val active = system.awaitActiveNotifications { posted -> posted.none(::isLiveOuting) }

        assertTrue(active.none(::isLiveOuting))
    }
}

private class StoppedClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}
