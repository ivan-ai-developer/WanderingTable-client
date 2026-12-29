package ru.gohasoft.wanderingtable.domain.game.model.table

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
