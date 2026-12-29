package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_pages",
    indices = [Index(value = ["userId", "page"], unique = true)],
)
internal data class HistoryPageDbo(
    val userId: String,
    val page: Int,
    val serverPage: Int,
    val size: Int,
    val totalElements: Int,
    val totalPages: Int,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
