package ru.gohasoft.wanderingtable.data.game.mapper.history

import java.time.Instant
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryEntryDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryEntrySnapshot
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryMemberDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPageDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistoryPlayerDbo
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistorySnapshot
import ru.gohasoft.wanderingtable.data.game.mapper.event.toGameEvents
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventDto
import ru.gohasoft.wanderingtable.domain.game.model.event.EventMember
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventType
import ru.gohasoft.wanderingtable.domain.game.model.history.GameHistoryPage

internal fun PageDto<EventDto>.toGameHistoryPage() = GameHistoryPage(
    games = toGameEvents().filter { event ->
        event.status == GameEventStatus.FINISHED &&
            (event.type == GameEventType.REGULAR_GAME || event.type == GameEventType.TOURNAMENT_GAME)
    },
    // Unknown rows can be dropped by the mapper, so use the server's page count.
    nextPage = (page + 1).takeIf { it < totalPages },
)

internal fun PageDto<EventDto>.toSnapshot(userId: String, requested: Int) = HistorySnapshot(
    row = HistoryPageDbo(userId, requested, page, size, totalElements, totalPages),
    entries = toGameHistoryPage().games.mapIndexed { index, event -> event.toEntry(index) },
)

private fun GameEvent.toEntry(position: Int) = HistoryEntrySnapshot(
    row = HistoryEntryDbo(
        pageId = 0,
        position = position,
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
        createdAt = createdAt.toString(),
        startsAt = startsAt?.toString(),
        durationMinutes = durationMinutes,
        tableNumber = tableNumber,
        hasParticipants = participants != null,
    ),
    players = participants.orEmpty().mapIndexed { i, player -> HistoryPlayerDbo(0, i, player) },
    members = members.mapIndexed { i, member ->
        HistoryMemberDbo(0, i, member.id, member.name, member.wins, member.gameWins, member.gamePlays, member.hasAvatar)
    },
    tables = tables.mapIndexed { i, table -> table.toHistoryTable(i) },
)

internal fun HistorySnapshot.toPage() = GameHistoryPage(
    games = entries.sortedBy { it.row.position }.mapNotNull { it.toEvent() },
    nextPage = (row.serverPage + 1).takeIf { it < row.totalPages },
)

private fun HistoryEntrySnapshot.toEvent(): GameEvent? = with(row) {
    GameEvent(
        id = id,
        type = GameEventType.entries.find { it.name == type } ?: return null,
        title = title,
        description = description,
        gameId = gameId,
        creatorId = creatorId,
        status = GameEventStatus.entries.find { it.name == status } ?: return null,
        minParticipants = minParticipants,
        maxParticipants = maxParticipants,
        participantsCount = participantsCount,
        createdAt = Instant.parse(createdAt),
        startsAt = startsAt?.let(Instant::parse),
        durationMinutes = durationMinutes,
        tableNumber = tableNumber,
        participants = if (hasParticipants) players.sortedBy { it.position }.map { it.userId } else null,
        tables = tables.sortedBy { it.row.position }.map { it.toTable() },
        members = members.sortedBy { it.position }.map {
            EventMember(it.id, it.name, it.wins, it.gameWins, it.gamePlays, it.hasAvatar)
        },
    )
}
