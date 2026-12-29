package ru.gohasoft.wanderingtable.data.game.remote.table.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ClubTableDto(
    val id: String,
    val name: String,
    val description: String = "",
    val reservations: List<ReservationDto> = emptyList(),
    val canDelete: Boolean = false,
)
