package ru.gohasoft.wanderingtable.data.game.local.event.dbo

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached event shared by all schedules that reference it.
 *
 * `participants` is not stored: list responses omit it, so a cached row could only ever claim an
 * empty roster. The detail screen keeps reading it from the network.
 */
@Entity(tableName = "game_events")
internal data class GameEventDbo(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val description: String?,
    val gameId: String,
    val creatorId: String,
    val status: String,
    val minParticipants: Int,
    val maxParticipants: Int,
    val participantsCount: Int,
    val createdAt: Long,
    val startsAt: Long?,
    val durationMinutes: Int?,
)
