package ru.gohasoft.wanderingtable.data.main.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ClubTableDto(
    val id: String,
    val name: String,
    val description: String = "",
    val reservations: List<ReservationDto> = emptyList(),
    val canDelete: Boolean = false,
)

@Serializable
internal data class ReservationDto(
    val id: String,
    val eventId: String,
    val eventTitle: String? = null,
    val maintenance: Boolean,
    val startsAt: String,
    val endsAt: String? = null,
)

@Serializable
internal data class CreateTableDto(val name: String, val description: String)

@Serializable
internal data class MaintenanceDto(val startsAt: String, val endsAt: String?)

@Serializable
internal data class ReleaseTableDto(val reservationId: String, val expectedEventId: String, val confirmed: Boolean)
