package ru.gohasoft.wanderingtable.data.game.mapper.event

import java.time.Instant
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.local.event.dbo.GameEventDbo
import ru.gohasoft.wanderingtable.data.game.mapper.enumOrNull
import ru.gohasoft.wanderingtable.data.game.mapper.instantOrNull
import ru.gohasoft.wanderingtable.data.game.mapper.table.toClubTable
import ru.gohasoft.wanderingtable.data.game.mapper.unmappable
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventDto
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.PlayerResultDto
import ru.gohasoft.wanderingtable.domain.game.model.event.EventMember
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventType
import ru.gohasoft.wanderingtable.domain.game.model.event.PlayerResult

internal fun PageDto<EventDto>.toGameEvents(): List<GameEvent> =
    content.mapNotNull(EventDto::toGameEventOrNull)

internal fun EventDto.toGameEvent(): GameEvent = toGameEventOrNull() ?: unmappable("event", id)

internal fun EventDto.toGameEventOrNull(): GameEvent? {
    val eventType = enumOrNull<GameEventType>(type) ?: return null
    val eventStatus = enumOrNull<GameEventStatus>(status) ?: return null
    val created = instantOrNull(createdAt) ?: return null
    return GameEvent(
        id = id,
        type = eventType,
        title = title,
        description = description,
        gameId = gameId,
        creatorId = creatorId,
        status = eventStatus,
        minParticipants = minParticipants,
        maxParticipants = maxParticipants,
        participantsCount = participantsCount,
        createdAt = created,
        startsAt = startsAt?.let(::instantOrNull),
        durationMinutes = durationMinutes,
        participants = participants,
        tables = tables.orEmpty().map { it.toClubTable() },
        tableNumber = tableNumber,
        members = members.orEmpty().map {
            EventMember(it.id, it.name, it.wins, it.gameWins, it.gamePlays, it.hasAvatar)
        },
    )
}

internal fun PlayerResult.toDto(): PlayerResultDto = when (this) {
    is PlayerResult.Points -> PlayerResultDto(userId, score = score)
    is PlayerResult.Placement -> PlayerResultDto(userId, place = place)
    is PlayerResult.Outcome -> PlayerResultDto(userId, outcome = outcome.name)
}

internal fun GameEvent.toGameEventDbo(): GameEventDbo = GameEventDbo(
    id = id,
    type = type.name,
    title = title,
    description = description,
    gameId = gameId,
    creatorId = creatorId,
    status = status.name,
    minParticipants = minParticipants,
    maxParticipants = maxParticipants,
    participantsCount = participantsCount,
    createdAt = createdAt.toEpochMilli(),
    startsAt = startsAt?.toEpochMilli(),
    durationMinutes = durationMinutes,
)

internal fun List<GameEventDbo>.toGameEventsFromCache(): List<GameEvent> =
    mapNotNull(GameEventDbo::toGameEventOrNull)

internal fun GameEventDbo.toGameEventOrNull(): GameEvent? {
    val eventType = enumOrNull<GameEventType>(type) ?: return null
    val eventStatus = enumOrNull<GameEventStatus>(status) ?: return null
    return GameEvent(
        id = id,
        type = eventType,
        title = title,
        description = description,
        gameId = gameId,
        creatorId = creatorId,
        status = eventStatus,
        minParticipants = minParticipants,
        maxParticipants = maxParticipants,
        participantsCount = participantsCount,
        createdAt = Instant.ofEpochMilli(createdAt),
        startsAt = startsAt?.let(Instant::ofEpochMilli),
        durationMinutes = durationMinutes,
        // List responses omit the roster, so nothing was ever stored to hand back here.
        participants = null,
    )
}
