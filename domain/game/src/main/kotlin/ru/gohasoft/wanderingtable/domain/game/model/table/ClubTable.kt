package ru.gohasoft.wanderingtable.domain.game.model.table

data class ClubTable(
    val id: String,
    val name: String,
    val description: String,
    val reservations: List<TableReservation> = emptyList(),
    val canDelete: Boolean = reservations.isEmpty(),
)
