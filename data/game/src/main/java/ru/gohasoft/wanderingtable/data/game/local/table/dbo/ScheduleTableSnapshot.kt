package ru.gohasoft.wanderingtable.data.game.local.table.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class ScheduleTableSnapshot(
    @Embedded val row: ScheduleTableDbo,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "tableRowId",
        entity = ScheduleReservationDbo::class,
    )
    val reservations: List<ScheduleReservationDbo>,
)
