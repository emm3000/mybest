package com.emm.mybest.data.outing

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.data.OutingRepositoryImpl
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.usecase.outing.CutWristbandUseCase
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseResult
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private const val OUTINGS = 30
private const val QUICK_TAPS = 4
private const val SECONDS_PER_DAY = 86_400L
private val DRINK_PRICE = Money(25_00)
private val FRIDAY_NIGHT = Instant.parse("2026-11-07T03:00:00Z")

class OutingTransactionIntegrationTest {

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun every_drink_logged_around_a_cut_is_counted_by_it_or_refused() = runBlocking(Dispatchers.Default) {
        val outings = OutingRepositoryImpl(database.outingDao(), database.wonNightDao(), database.noOutingAnswerDao())
        val expenses = OutingExpenseRepositoryImpl(database.outingExpenseDao())
        val transaction = OutingTransactionImpl(database)
        repeat(OUTINGS) { daysBefore ->
            val clock = AppDayClock(DaysBefore(daysBefore)) { TimeZone.of("America/Lima") }
            val logExpense = LogOutingExpenseUseCase(outings, expenses, transaction, clock)
            val outingId = outings.recordPlanned(clock.today(), Limits(Money(100_00), drinks = 3, LocalTime(2, 0)))

            val taps = List(QUICK_TAPS) { async { logExpense(DRINK_PRICE, isDrink = true) } }
            launch { CutWristbandUseCase(outings, expenses, transaction, clock)() }.join()
            val logged = taps.awaitAll().count { it == LogOutingExpenseResult.Logged }

            val checkIn = outings.observeAll().first().first { it.id == outingId }.checkIn
            assertEquals(logged, checkIn?.drinks)
            assertEquals(logged, expenses.observeInLoggedOrder(outingId).first().size)
        }
    }
}

private class DaysBefore(private val days: Int) : Clock {
    override fun now(): Instant = Instant.fromEpochSeconds(FRIDAY_NIGHT.epochSeconds - days * SECONDS_PER_DAY)
}
