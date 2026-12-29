package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class HistoryTableSnapshot(
    @Embedded val row: HistoryTableDbo,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "tableRowId",
        entity = HistoryReservationDbo::class,
    )
    val reservations: List<HistoryReservationDbo>,
)
