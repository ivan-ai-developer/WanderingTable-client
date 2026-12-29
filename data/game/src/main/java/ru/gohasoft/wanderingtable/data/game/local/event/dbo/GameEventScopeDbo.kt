package ru.gohasoft.wanderingtable.data.game.local.event.dbo

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "game_event_scopes",
    primaryKeys = ["scope", "eventId"],
    foreignKeys = [
        ForeignKey(
            entity = GameEventDbo::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("eventId")],
)
internal data class GameEventScopeDbo(
    val scope: String,
    val eventId: String,
    val position: Int,
)
