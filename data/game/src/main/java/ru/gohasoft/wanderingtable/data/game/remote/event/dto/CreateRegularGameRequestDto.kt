package ru.gohasoft.wanderingtable.data.game.remote.event.dto

import kotlinx.serialization.Serializable

/** POST /events/regular-games */
@Serializable
internal data class CreateRegularGameRequestDto(
    val gameId: String,
    val title: String,
    val description: String,
    val startsAt: String,
    val durationMinutes: Int,
    val minParticipants: Int,
    val maxParticipants: Int,
    val tableIds: List<String>,
)
