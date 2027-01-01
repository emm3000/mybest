package com.emm.mybest.data.outing

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.money.Money
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.data.OutingRepositoryImpl
import com.emm.mybest.data.entities.OutingEntity
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.OutingKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private const val FIRST_LOGGED_AT = 1_794_024_000_000
private const val ONE_HOUR_MS = 3_600_000

class OutingExpenseDaoIntegrationTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: OutingExpenseDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.outingExpenseDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun expenses_come_back_in_insertion_order_even_if_the_clock_moved_back() = runBlocking {
        val outingId = insertOuting(LocalDate(2026, 11, 6))
        dao.insert(expense(outingId, amountCents = 2_500))
        dao.insert(expense(outingId, amountCents = 1_200, loggedAtEpochMs = FIRST_LOGGED_AT - ONE_HOUR_MS))

        assertEquals(listOf(2_500L, 1_200L), amountsOf(outingId))
    }

    @Test
    fun delete_last_inserted_removes_one_row_of_that_outing_only_even_if_the_clock_moved_back() = runBlocking {
        val friday = insertOuting(LocalDate(2026, 11, 6))
        val saturday = insertOuting(LocalDate(2026, 11, 7))
        dao.insert(expense(friday, amountCents = 2_500))
        dao.insert(expense(friday, amountCents = 1_200, loggedAtEpochMs = FIRST_LOGGED_AT - ONE_HOUR_MS))
        dao.insert(expense(saturday, amountCents = 900))

        dao.deleteLastInserted(friday)

        assertEquals(listOf(2_500L), amountsOf(friday))
        assertEquals(listOf(900L), amountsOf(saturday))
    }

    @Test
    fun delete_last_inserted_changes_nothing_when_the_outing_has_no_expense() = runBlocking {
        val friday = insertOuting(LocalDate(2026, 11, 6))
        val saturday = insertOuting(LocalDate(2026, 11, 7))
        dao.insert(expense(saturday, amountCents = 900))

        dao.deleteLastInserted(friday)

        assertEquals(listOf(900L), amountsOf(saturday))
    }

    @Test
    fun saving_the_check_in_of_an_outing_keeps_its_expenses() = runBlocking {
        val outingId = insertOuting(LocalDate(2026, 11, 6))
        dao.insert(expense(outingId, amountCents = 2_500))

        OutingRepositoryImpl(database.outingDao(), database.wonNightDao(), database.noOutingAnswerDao())
            .saveCheckIn(outingId, CheckIn(Money(90_00), drinks = 1, returnTime = LocalTime(1, 30), mood = 4))

        assertEquals(listOf(2_500L), amountsOf(outingId))
    }

    private suspend fun insertOuting(appDay: LocalDate): Long =
        database.outingDao().insert(OutingEntity(appDay = appDay, kind = OutingKind.PLANNED))

    private suspend fun amountsOf(outingId: Long): List<Long> =
        dao.observeInInsertionOrder(outingId).first().map { it.amountCents }

    private fun expense(outingId: Long, amountCents: Long, loggedAtEpochMs: Long = FIRST_LOGGED_AT) =
        OutingExpenseEntity(
            outingId = outingId,
            loggedAtEpochMs = loggedAtEpochMs,
            amountCents = amountCents,
            isDrink = true,
        )
}
