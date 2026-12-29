package ru.gohasoft.wanderingtable.data.game.local.table.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class ScheduleSnapshot(
    @Embedded val row: ScheduleWindowDbo,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "windowId",
        entity = ScheduleTableDbo::class,
    )
    val tables: List<ScheduleTableSnapshot>,
)
