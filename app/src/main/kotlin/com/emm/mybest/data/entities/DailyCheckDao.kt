package com.emm.mybest.data.entities

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.emm.mybest.domain.models.DailyCheckType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface DailyCheckDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(check: DailyCheckEntity)

    @Query("DELETE FROM daily_check WHERE app_day = :appDay AND type = :type AND is_done = :isDone")
    suspend fun delete(appDay: LocalDate, type: DailyCheckType, isDone: Boolean): Int

    @Transaction
    suspend fun toggle(check: DailyCheckEntity) {
        val removed = delete(check.appDay, check.type, check.isDone)
        if (removed == 0) upsert(check)
    }

    @Query(
        """
        SELECT * FROM daily_check
        WHERE app_day BETWEEN :from AND :to
        ORDER BY app_day ASC, type ASC
    """,
    )
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyCheckEntity>>
}
