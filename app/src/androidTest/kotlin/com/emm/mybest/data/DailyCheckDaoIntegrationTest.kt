package com.emm.mybest.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.data.entities.DailyCheckDao
import com.emm.mybest.data.entities.DailyCheckEntity
import com.emm.mybest.domain.models.DailyCheckType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DailyCheckDaoIntegrationTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: DailyCheckDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dailyCheckDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsert_replaces_check_for_same_app_day_and_type() = runBlocking {
        val appDay = LocalDate(2026, 10, 23)

        dao.upsert(DailyCheckEntity(appDay = appDay, type = DailyCheckType.GYM, isDone = true))
        dao.upsert(DailyCheckEntity(appDay = appDay, type = DailyCheckType.GYM, isDone = false))
        dao.upsert(DailyCheckEntity(appDay = appDay, type = DailyCheckType.ALCOHOL, isDone = true))

        val checks = dao.observeRange(appDay, appDay).first()
        assertEquals(
            listOf(
                DailyCheckEntity(appDay = appDay, type = DailyCheckType.ALCOHOL, isDone = true),
                DailyCheckEntity(appDay = appDay, type = DailyCheckType.GYM, isDone = false),
            ),
            checks,
        )
    }

    @Test
    fun observe_range_includes_both_ends_and_excludes_outside_days() = runBlocking {
        val from = LocalDate(2026, 10, 19)
        val to = LocalDate(2026, 10, 25)
        listOf(LocalDate(2026, 10, 18), from, to, LocalDate(2026, 10, 26)).forEach { day ->
            dao.upsert(DailyCheckEntity(appDay = day, type = DailyCheckType.DIET, isDone = true))
        }

        val days = dao.observeRange(from, to).first().map { it.appDay }

        assertEquals(listOf(from, to), days)
    }

    @Test
    fun toggling_a_stored_answer_removes_only_that_day_and_check() = runBlocking {
        val answer = DailyCheckEntity(LocalDate(2026, 10, 23), DailyCheckType.ALCOHOL, isDone = false)
        val others = listOf(
            answer.copy(appDay = LocalDate(2026, 10, 22)),
            answer.copy(type = DailyCheckType.GYM, isDone = true),
        )
        (others + answer).forEach { dao.upsert(it) }

        dao.toggle(answer)

        assertEquals(others, dao.observeRange(others.first().appDay, answer.appDay).first())
    }

    @Test
    fun toggling_over_the_opposite_answer_replaces_it() = runBlocking {
        val notDrank = DailyCheckEntity(LocalDate(2026, 10, 23), DailyCheckType.ALCOHOL, isDone = false)
        dao.upsert(notDrank.copy(isDone = true))

        dao.toggle(notDrank)

        assertEquals(listOf(notDrank), dao.observeRange(notDrank.appDay, notDrank.appDay).first())
    }

    @Test
    fun two_toggles_at_once_leave_the_day_as_it_was() = runBlocking {
        val gym = DailyCheckEntity(LocalDate(2026, 10, 23), DailyCheckType.GYM, isDone = true)

        repeat(100) {
            List(2) { launch(Dispatchers.Default) { dao.toggle(gym) } }.joinAll()

            assertEquals(emptyList<DailyCheckEntity>(), dao.observeRange(gym.appDay, gym.appDay).first())
        }
    }
}
