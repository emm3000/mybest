package com.emm.mybest.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.PurchaseGoal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private val SATURDAY = LocalDate(2026, 10, 24)

class PurchaseGoalDaoIntegrationTest {

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun clearing_the_purchase_goal_removes_its_contributions() = runBlocking {
        val goalRepository = PurchaseGoalRepositoryImpl(database.purchaseGoalDao())
        goalRepository.saveGoal(PurchaseGoal("Bicicleta", Money(150_000)))
        goalRepository.addContribution(LocalDate(2026, 10, 23), Money(5_000))

        goalRepository.clearGoal()

        assertNull(goalRepository.observeGoal().first())
        assertTrue(goalRepository.observeContributions().first().isEmpty())
    }

    @Test
    fun two_leftovers_of_one_outing_leave_one_contribution() = runBlocking {
        val goalRepository = PurchaseGoalRepositoryImpl(database.purchaseGoalDao())

        val areAdded = List(2) { goalRepository.addOutingLeftoverOnce(outingId = 7, SATURDAY, Money(4_000)) }

        assertEquals(listOf(true, false), areAdded)
        assertEquals(listOf(7L), goalRepository.observeContributions().first().map { it.outingId })
    }

    @Test
    fun two_contributions_with_no_outing_are_both_kept() = runBlocking {
        val goalRepository = PurchaseGoalRepositoryImpl(database.purchaseGoalDao())

        repeat(2) { goalRepository.addContribution(SATURDAY, Money(4_000)) }

        assertEquals(listOf(null, null), goalRepository.observeContributions().first().map { it.outingId })
    }
}
