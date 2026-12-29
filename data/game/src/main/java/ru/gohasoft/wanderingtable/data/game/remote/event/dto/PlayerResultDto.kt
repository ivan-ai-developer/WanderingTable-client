package ru.gohasoft.wanderingtable.data.game.remote.event.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class PlayerResultDto(
    val userId: String,
    val score: Int? = null,
    val place: Int? = null,
    val outcome: String? = null,
)
