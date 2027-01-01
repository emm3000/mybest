package com.emm.mybest.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDate

/**
 * One real contribution to the purchase goal on an app day, with its amount stored as cents.
 */
@Entity(
    tableName = "goal_contribution",
    indices = [Index(value = ["outing_id"], unique = true)],
)
data class GoalContributionEntity(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "app_day")
    val appDay: LocalDate,

    @ColumnInfo(name = "amount_cents")
    val amountCents: Long,

    @ColumnInfo(name = "outing_id")
    val outingId: Long? = null,
)
