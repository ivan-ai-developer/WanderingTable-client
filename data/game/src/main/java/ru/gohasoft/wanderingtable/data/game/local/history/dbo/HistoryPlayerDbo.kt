package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_players",
    foreignKeys = [ForeignKey(
        entity = HistoryEntryDbo::class,
        parentColumns = ["rowId"],
        childColumns = ["entryId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["entryId", "position"], unique = true)],
)
internal data class HistoryPlayerDbo(
    val entryId: Long,
    val position: Int,
    val userId: String,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
