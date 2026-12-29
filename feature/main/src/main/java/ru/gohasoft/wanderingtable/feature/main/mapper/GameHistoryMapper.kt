package ru.gohasoft.wanderingtable.feature.main.mapper

import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventType
import ru.gohasoft.wanderingtable.feature.main.model.GameHistoryItemUi

internal fun GameEvent.toGameHistoryItemUi(catalogue: Map<String, Game>): GameHistoryItemUi {
    val gameName = catalogue[gameId]?.name ?: title
    return GameHistoryItemUi(
        id = id,
        title = gameName,
        eventTitle = title.takeIf { it.isNotBlank() && it != gameName },
        dateTime = (startsAt ?: createdAt).toHistoryLabel(),
        players = participantsCount,
        isTournamentGame = type == GameEventType.TOURNAMENT_GAME,
    )
}
