package ru.gohasoft.wanderingtable.data.game.remote.table.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ReservationDto(
    val id: String,
    val eventId: String,
    val eventTitle: String? = null,
    val maintenance: Boolean,
    val startsAt: String,
    val endsAt: String? = null,
)
