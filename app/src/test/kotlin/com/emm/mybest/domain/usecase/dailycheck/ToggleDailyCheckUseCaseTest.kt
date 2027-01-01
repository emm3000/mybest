package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val THURSDAY = LocalDate(2026, 10, 22)
private val FRIDAY = LocalDate(2026, 10, 23)
private val LIVE = Outing(1, FRIDAY, OutingKind.PLANNED, Limits(Money(100_00), 3, LocalTime(2, 0)), checkIn = null)
private val NOT_DRANK = DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = false)
private val DRANK = DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = true)

class ToggleDailyCheckUseCaseTest {

    private fun closedWith(drinks: Int): Outing =
        LIVE.copy(checkIn = CheckIn(Money(50_00), drinks, LocalTime(1, 0), mood = null))

    private fun toggleOn(repository: FakeDailyCheckRepository, vararg outings: Outing) =
        ToggleDailyCheckUseCase(repository, FakeOutingRepository(outings.toList()))

    @Test
    fun `one tap marks gym, diet and English as done`() = runTest {
        val types = listOf(DailyCheckType.GYM, DailyCheckType.DIET, DailyCheckType.ENGLISH)
        val repository = FakeDailyCheckRepository()

        types.forEach { toggleOn(repository)(FRIDAY, it) }

        assertEquals(types.map { DailyCheck(FRIDAY, it, isDone = true) }, repository.stored)
    }

    @Test
    fun `one tap on No tomo records that the user did not drink`() = runTest {
        val repository = FakeDailyCheckRepository()

        toggleOn(repository)(FRIDAY, DailyCheckType.ALCOHOL)

        assertEquals(listOf(NOT_DRANK), repository.stored)
    }

    @Test
    fun `a second tap on No tomo leaves the day unanswered`() = runTest {
        val repository = FakeDailyCheckRepository(listOf(NOT_DRANK))

        toggleOn(repository)(FRIDAY, DailyCheckType.ALCOHOL)

        assertEquals(emptyList<DailyCheck>(), repository.stored)
    }

    @Test
    fun `removing a mark keeps the other days and the other checks`() = runTest {
        val others = listOf(
            DailyCheck(THURSDAY, DailyCheckType.GYM, isDone = true),
            DailyCheck(FRIDAY, DailyCheckType.DIET, isDone = true),
            NOT_DRANK,
        )
        val repository = FakeDailyCheckRepository(others + DailyCheck(FRIDAY, DailyCheckType.GYM, isDone = true))

        toggleOn(repository)(FRIDAY, DailyCheckType.GYM)

        assertEquals(others, repository.stored)
    }

    @Test
    fun `No tomo changes nothing once an outing of the day was closed with a drink`() = runTest {
        val repository = FakeDailyCheckRepository(listOf(DRANK))

        toggleOn(repository, closedWith(drinks = 1))(FRIDAY, DailyCheckType.ALCOHOL)

        assertEquals(listOf(DRANK), repository.stored)
    }

    @Test
    fun `an outing closed with a drink does not stop the other checks`() = runTest {
        val repository = FakeDailyCheckRepository(listOf(DRANK))

        toggleOn(repository, closedWith(drinks = 1))(FRIDAY, DailyCheckType.DIET)

        assertEquals(listOf(DRANK, DailyCheck(FRIDAY, DailyCheckType.DIET, isDone = true)), repository.stored)
    }

    @Test
    fun `No tomo can be answered during a live outing and after one closed without drinks`() = runTest {
        listOf(LIVE, closedWith(drinks = 0)).forEach { outing ->
            val repository = FakeDailyCheckRepository()

            toggleOn(repository, outing)(FRIDAY, DailyCheckType.ALCOHOL)

            assertEquals(listOf(NOT_DRANK), repository.stored)
        }
    }
}
