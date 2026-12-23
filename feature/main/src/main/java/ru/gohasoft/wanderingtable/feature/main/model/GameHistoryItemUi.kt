package ru.gohasoft.wanderingtable.feature.main.model

internal data class GameHistoryItemUi(
    val id: String,
    val title: String,
    val eventTitle: String?,
    val dateTime: String,
    val players: Int,
    val isTournamentGame: Boolean,
)
