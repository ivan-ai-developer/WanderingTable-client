package ru.gohasoft.wanderingtable.data.main.repository

import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEvent
import ru.gohasoft.wanderingtable.core.domain.model.event.GameHistoryPage
import ru.gohasoft.wanderingtable.core.domain.model.event.PlayerResult
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.core.domain.repository.GameEventRepository
import ru.gohasoft.wanderingtable.data.main.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.main.mapper.toGameEvent
import ru.gohasoft.wanderingtable.data.main.mapper.toGameEvents
import ru.gohasoft.wanderingtable.data.main.mapper.toGameHistoryPage
import ru.gohasoft.wanderingtable.data.main.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.main.remote.dto.CreateRegularGameRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.EventDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.FinishGameDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.toDto

/**
 * The two schedule lists — the club's and the user's own — are cached under separate scopes,
 * because the same play belongs to both and each list is refreshed on its own.
 *
 * Only the lists are cached. A single event is not: list responses omit `participants`, so a
 * cached row could only ever claim an empty roster, and the detail screen is the one place that
 * needs the real one.
 */
internal class OfflineFirstGameEventRepository @Inject constructor(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource,
) : GameEventRepository {

    override fun getEvents(status: GameEventStatus?): Flow<Result<List<GameEvent>>> =
        observeSchedule(LocalDataSource.clubScope(status?.name)) {
            remoteDataSource.getEvents(status?.name).toGameEvents()
        }

    override fun getEvent(eventId: String): Flow<Result<GameEvent>> =
        ResultFlow.onlineOnly { remoteDataSource.getEvent(eventId).toGameEvent() }

    override fun getMemberAvatar(eventId: String, userId: String): Flow<Result<ByteArray>> =
        ResultFlow.onlineOnly { remoteDataSource.getMemberAvatar(eventId, userId) }

    override fun getUserGames(userId: String): Flow<Result<List<GameEvent>>> =
        observeSchedule(LocalDataSource.userScope(userId)) {
            remoteDataSource.getUserGames(userId).toGameEvents()
        }

    override fun getGameHistory(userId: String, page: Int): Flow<Result<GameHistoryPage>> {
        // Keep the page boundary and its rows together, separate from the active schedule.
        val scope = "history:$userId:$page"
        return ResultFlow.offlineFirst(
            query = {
                localDataSource.observeSchedule(scope).distinctUntilChanged().map { payload ->
                    payload?.let { Json.decodeFromString<PageDto<EventDto>>(it).toGameHistoryPage() }
                }
            },
            fetch = { remoteDataSource.getGameHistory(userId, page) },
            saveFetchResult = { fetched, _ ->
                localDataSource.saveSchedule(scope, Json.encodeToString(fetched))
            },
        )
    }

    private fun observeSchedule(
        scope: String,
        fetch: suspend () -> List<GameEvent>,
    ): Flow<Result<List<GameEvent>>> =
        ResultFlow.offlineFirst(
            query = { localDataSource.getEvents(scope) },
            fetch = {
                val knownIds = localDataSource.getCachedEventIds(scope)
                fetch() to knownIds
            },
            saveFetchResult = { (events, knownIds), _ ->
                localDataSource.saveEvents(scope, events, knownIds)
            },
        )

    override fun createRegularGame(
        gameId: String,
        title: String,
        description: String?,
        startsAt: Instant,
        durationMinutes: Int,
        minParticipants: Int,
        maxParticipants: Int,
        tableIds: List<String>,
    ): Flow<Result<GameEvent>> = ResultFlow.onlineOnly {
        val event = remoteDataSource.createRegularGame(
            CreateRegularGameRequestDto(
                gameId = gameId,
                title = title,
                description = description.orEmpty(),
                startsAt = startsAt.toString(),
                durationMinutes = durationMinutes,
                minParticipants = minParticipants,
                maxParticipants = maxParticipants,
                tableIds = tableIds,
            )
        ).toGameEvent()
        localDataSource.cacheCreatedEvent(event)
        event
    }

    override fun join(eventId: String): Flow<Result<GameEvent>> =
        ResultFlow.onlineOnly { remoteDataSource.joinEvent(eventId).toGameEvent() }

    override fun leave(eventId: String): Flow<Result<Unit>> =
        ResultFlow.onlineOnly { remoteDataSource.leaveEvent(eventId) }

    override fun start(eventId: String) = changeStatus {
        remoteDataSource.startEvent(eventId).toGameEvent()
    }

    override fun finish(eventId: String, results: List<PlayerResult>) = changeStatus {
        remoteDataSource.finishEvent(eventId, FinishGameDto(results.map { it.toDto() })).toGameEvent()
    }

    override fun cancel(eventId: String) = changeStatus {
        remoteDataSource.cancelEvent(eventId).toGameEvent()
    }

    private fun changeStatus(request: suspend () -> GameEvent): Flow<Result<GameEvent>> =
        ResultFlow.onlineOnly {
            val event = request()
            localDataSource.cacheUpdatedEvent(event)
            event
        }
}
