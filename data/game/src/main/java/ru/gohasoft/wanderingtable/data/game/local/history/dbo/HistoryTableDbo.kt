package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_tables",
    foreignKeys = [ForeignKey(
        entity = HistoryEntryDbo::class,
        parentColumns = ["rowId"],
        childColumns = ["entryId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["entryId", "position"], unique = true)],
)
internal data class HistoryTableDbo(
    val entryId: Long,
    val position: Int,
    val id: String,
    val name: String,
    val description: String,
    val canDelete: Boolean,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
