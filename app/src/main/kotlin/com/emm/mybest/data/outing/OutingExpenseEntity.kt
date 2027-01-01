package com.emm.mybest.data.outing

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.emm.mybest.data.entities.OutingEntity

@Entity(
    tableName = "outing_expense",
    foreignKeys = [
        ForeignKey(
            entity = OutingEntity::class,
            parentColumns = ["id"],
            childColumns = ["outing_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("outing_id")],
)
data class OutingExpenseEntity(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "outing_id")
    val outingId: Long,

    @ColumnInfo(name = "logged_at_epoch_ms")
    val loggedAtEpochMs: Long,

    @ColumnInfo(name = "amount_cents")
    val amountCents: Long,

    @ColumnInfo(name = "is_drink")
    val isDrink: Boolean,
)
