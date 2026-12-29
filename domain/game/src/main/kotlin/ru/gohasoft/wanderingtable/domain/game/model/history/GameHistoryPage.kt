package ru.gohasoft.wanderingtable.domain.game.model.history

import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent

/** The next zero-based page number is absent at the end of the player's history. */
data class GameHistoryPage(
    val games: List<GameEvent>,
    val nextPage: Int?,
)
