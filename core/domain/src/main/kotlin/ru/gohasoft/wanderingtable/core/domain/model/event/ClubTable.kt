package ru.gohasoft.wanderingtable.core.domain.model.event

import java.time.Instant

data class TableReservation(
    val id: String,
    val tableId: String,
    val eventId: String,
    val eventTitle: String?,
    val maintenance: Boolean,
    val startsAt: Instant,
    val endsAt: Instant?,
)

data class ClubTable(
    val id: String,
    val name: String,
    val description: String,
    val reservations: List<TableReservation> = emptyList(),
    val canDelete: Boolean = reservations.isEmpty(),
)
