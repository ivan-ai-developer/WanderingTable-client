package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class HistorySnapshot(
    @Embedded val row: HistoryPageDbo,
    @Relation(
        parentColumn = "rowId",
        entityColumn = "pageId",
        entity = HistoryEntryDbo::class,
    )
    val entries: List<HistoryEntrySnapshot>,
)
