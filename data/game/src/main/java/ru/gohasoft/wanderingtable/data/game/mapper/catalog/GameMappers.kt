package ru.gohasoft.wanderingtable.data.game.mapper.catalog

import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.local.catalog.dbo.GameDbo
import ru.gohasoft.wanderingtable.data.game.mapper.enumOrNull
import ru.gohasoft.wanderingtable.data.game.mapper.unmappable
import ru.gohasoft.wanderingtable.data.game.remote.catalog.dto.GameDto
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.catalog.GameResultType

internal fun PageDto<GameDto>.toGames(): List<Game> = content.mapNotNull(GameDto::toGameOrNull)

internal fun GameDto.toGame(): Game = toGameOrNull() ?: unmappable("game", id)

internal fun GameDto.toGameOrNull(): Game? {
    val type = enumOrNull<GameResultType>(resultType) ?: return null
    return Game(
        id = id,
        name = name,
        description = description,
        minPlayers = minPlayers,
        maxPlayers = maxPlayers,
        resultType = type,
    )
}

internal fun List<Game>.toGameDbos(): List<GameDbo> = map(Game::toGameDbo)

internal fun Game.toGameDbo(): GameDbo = GameDbo(
    id = id,
    name = name,
    description = description,
    minPlayers = minPlayers,
    maxPlayers = maxPlayers,
    resultType = resultType.name,
)

internal fun List<GameDbo>.toGamesFromCache(): List<Game> = mapNotNull(GameDbo::toGameOrNull)

internal fun GameDbo.toGameOrNull(): Game? {
    val type = enumOrNull<GameResultType>(resultType) ?: return null
    return Game(
        id = id,
        name = name,
        description = description,
        minPlayers = minPlayers,
        maxPlayers = maxPlayers,
        resultType = type,
    )
}
