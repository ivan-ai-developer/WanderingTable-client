package ru.gohasoft.wanderingtable.data.game.remote

import javax.inject.Inject
import javax.inject.Singleton
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.remote.catalog.api.GamesApi
import ru.gohasoft.wanderingtable.data.game.remote.catalog.dto.CreateGameRequestDto
import ru.gohasoft.wanderingtable.data.game.remote.catalog.dto.GameDto
import ru.gohasoft.wanderingtable.data.game.remote.event.api.EventsApi
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.CreateRegularGameRequestDto
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventDto
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.FinishGameDto
import ru.gohasoft.wanderingtable.data.game.remote.table.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.CreateTableDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.MaintenanceDto
import ru.gohasoft.wanderingtable.data.game.remote.table.dto.ReleaseTableDto
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus

@Singleton
internal class RemoteDataSource @Inject constructor(
    private val gamesApi: GamesApi,
    private val eventsApi: EventsApi,
    private val tablesApi: ClubTablesApi,
) {
    suspend fun getGames(query: String?): PageDto<GameDto> =
        withErrorHandling { gamesApi.getGames(name = query?.takeIf(String::isNotBlank)) }

    suspend fun getGame(gameId: String): GameDto = withErrorHandling { gamesApi.getGame(gameId) }

    suspend fun createGame(body: CreateGameRequestDto): GameDto =
        withErrorHandling { gamesApi.createGame(body) }

    suspend fun getEvents(status: String?): PageDto<EventDto> =
        withErrorHandling { eventsApi.getEvents(status = status) }

    suspend fun getEvent(eventId: String): EventDto = withErrorHandling { eventsApi.getEvent(eventId) }

    suspend fun getMemberAvatar(eventId: String, userId: String): ByteArray = withErrorHandling {
        eventsApi.getMemberAvatar(eventId, userId).use { it.bytes() }
    }

    suspend fun getUserGames(userId: String): PageDto<EventDto> =
        withErrorHandling { eventsApi.getUserGames(userId) }

    suspend fun getGameHistory(userId: String, page: Int): PageDto<EventDto> = withErrorHandling {
        eventsApi.getUserGames(
            userId = userId,
            page = page,
            size = HISTORY_PAGE_SIZE,
            status = GameEventStatus.FINISHED.name,
        )
    }

    suspend fun createRegularGame(body: CreateRegularGameRequestDto): EventDto =
        withErrorHandling { eventsApi.createRegularGame(body) }

    suspend fun joinEvent(eventId: String): EventDto = withErrorHandling { eventsApi.join(eventId) }

    suspend fun leaveEvent(eventId: String) = withErrorHandling { eventsApi.leave(eventId) }

    suspend fun startEvent(eventId: String): EventDto = withErrorHandling { eventsApi.start(eventId) }

    suspend fun finishEvent(eventId: String, body: FinishGameDto): EventDto =
        withErrorHandling { eventsApi.finish(eventId, body).event }

    suspend fun cancelEvent(eventId: String): EventDto = withErrorHandling { eventsApi.cancel(eventId) }

    suspend fun getTables(freeOnly: Boolean, start: String, end: String) =
        withErrorHandling { tablesApi.getTables(freeOnly, start, end) }

    suspend fun createTable(body: CreateTableDto) = withErrorHandling { tablesApi.create(body) }

    suspend fun deleteTable(id: String) = withErrorHandling { tablesApi.delete(id) }

    suspend fun maintainTable(id: String, body: MaintenanceDto) =
        withErrorHandling { tablesApi.maintain(id, body) }

    suspend fun releaseTable(id: String, body: ReleaseTableDto) = withErrorHandling { tablesApi.release(id, body) }
}
