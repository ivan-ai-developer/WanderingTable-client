package ru.gohasoft.wanderingtable.data.game.remote.event.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class FinishGameDto(val results: List<PlayerResultDto>)
