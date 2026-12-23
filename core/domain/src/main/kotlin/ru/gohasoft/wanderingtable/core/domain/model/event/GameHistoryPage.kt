package ru.gohasoft.wanderingtable.core.domain.model.event

/** The next zero-based page number is absent at the end of the player's history. */
data class GameHistoryPage(
    val games: List<GameEvent>,
    val nextPage: Int?,
)
