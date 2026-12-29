package ru.gohasoft.wanderingtable.domain.game.model.catalog

/**
 * A board game in the club catalogue ("Carcassonne"), not a single play of it — that is
 * [ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent].
 */
data class Game(
    val id: String,
    val name: String,
    val description: String?,
    val minPlayers: Int?,
    val maxPlayers: Int?,
    val resultType: GameResultType,
)
