package ru.gohasoft.wanderingtable.data.game.remote.event.dto

import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ClubTableDto

@Serializable
internal data class EventDto(
    val id: String,
    val type: String,
    val title: String,
    val description: String? = null,
    val gameId: String,
    val creatorId: String,
    val status: String,
    val minParticipants: Int = 0,
    val maxParticipants: Int = 0,
    val participantsCount: Int = 0,
    val createdAt: String,
    val startsAt: String? = null,
    val durationMinutes: Int? = null,
    val participants: List<String>? = null,
    val tables: List<ClubTableDto>? = null,
    val tableNumber: Int? = null,
    val members: List<EventMemberDto>? = null,
)
