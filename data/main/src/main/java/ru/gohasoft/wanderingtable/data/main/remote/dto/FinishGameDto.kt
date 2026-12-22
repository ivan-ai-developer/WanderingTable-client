package ru.gohasoft.wanderingtable.data.main.remote.dto

import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerResult

@Serializable
internal data class FinishGameDto(val results: List<PlayerResultDto>)

@Serializable
internal data class PlayerResultDto(
    val userId: String,
    val score: Int? = null,
    val place: Int? = null,
    val outcome: String? = null,
)

@Serializable
internal data class FinishedGameDto(val event: EventDto)

internal fun PlayerResult.toDto(): PlayerResultDto = when (this) {
    is PlayerResult.Points -> PlayerResultDto(userId, score = score)
    is PlayerResult.Placement -> PlayerResultDto(userId, place = place)
    is PlayerResult.Outcome -> PlayerResultDto(userId, outcome = outcome.name)
}
