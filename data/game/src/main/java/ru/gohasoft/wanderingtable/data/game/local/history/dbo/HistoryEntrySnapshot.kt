package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class HistoryEntrySnapshot(
    @Embedded val row: HistoryEntryDbo,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "entryId",
        entity = HistoryTableDbo::class,
    )
    val tables: List<HistoryTableSnapshot>,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "entryId",
        entity = HistoryMemberDbo::class,
    )
    val members: List<HistoryMemberDbo>,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "entryId",
        entity = HistoryPlayerDbo::class,
    )
    val players: List<HistoryPlayerDbo>,
)
