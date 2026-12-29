package ru.gohasoft.wanderingtable.data.game.local.table.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_reservations",
    foreignKeys = [ForeignKey(
        entity = ScheduleTableDbo::class,
        parentColumns = ["rowId"],
        childColumns = ["tableRowId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["tableRowId", "position"], unique = true)],
)
internal data class ScheduleReservationDbo(
    val tableRowId: Long,
    val position: Int,
    val id: String,
    val eventId: String,
    val eventTitle: String?,
    val maintenance: Boolean,
    val startsAt: String,
    val endsAt: String?,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
