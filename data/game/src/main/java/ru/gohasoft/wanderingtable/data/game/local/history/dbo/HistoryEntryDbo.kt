package ru.gohasoft.wanderingtable.data.game.local.history.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_entries",
    foreignKeys = [ForeignKey(
        entity = HistoryPageDbo::class,
        parentColumns = ["rowId"],
        childColumns = ["pageId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["pageId", "position"], unique = true)],
)
internal data class HistoryEntryDbo(
    val pageId: Long,
    val position: Int,
    val id: String,
    val type: String,
    val title: String,
    val description: String?,
    val gameId: String,
    val creatorId: String,
    val status: String,
    val minParticipants: Int,
    val maxParticipants: Int,
    val participantsCount: Int,
    val createdAt: String,
    val startsAt: String?,
    val durationMinutes: Int?,
    val tableNumber: Int?,
    val hasParticipants: Boolean,
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
)
