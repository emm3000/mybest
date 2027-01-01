package com.emm.mybest.data.outing

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OutingExpenseDao {

    @Insert
    suspend fun insert(expense: OutingExpenseEntity)

    @Query("SELECT * FROM outing_expense WHERE outing_id = :outingId ORDER BY id ASC")
    fun observeInInsertionOrder(outingId: Long): Flow<List<OutingExpenseEntity>>

    @Query(
        """
        DELETE FROM outing_expense
        WHERE id = (SELECT MAX(id) FROM outing_expense WHERE outing_id = :outingId)
    """,
    )
    suspend fun deleteLastInserted(outingId: Long)
}
