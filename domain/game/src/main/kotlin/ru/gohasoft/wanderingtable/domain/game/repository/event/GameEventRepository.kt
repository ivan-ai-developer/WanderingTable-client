package ru.gohasoft.wanderingtable.domain.game.repository.event

import java.time.Instant
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.domain.game.model.event.PlayerResult
import ru.gohasoft.wanderingtable.domain.game.model.history.GameHistoryPage

interface GameEventRepository {

    /** The club schedule: every kind of event, newest first. [status] narrows it when set. */
    fun getEvents(status: GameEventStatus? = null): Flow<Result<List<GameEvent>>>

    /** A single event, with its `participants` filled in. */
    fun getEvent(eventId: String): Flow<Result<GameEvent>>

    /** JPEG for the host or a current participant, fetched independently of the roster. */
    fun getMemberAvatar(eventId: String, userId: String): Flow<Result<ByteArray>>

    /** Plays the given user took part in, most recent first. */
    fun getUserGames(userId: String): Flow<Result<List<GameEvent>>>

    /** One page of the user's completed regular and tournament games, newest first. */
    fun getGameHistory(userId: String, page: Int): Flow<Result<GameHistoryPage>>

    /** Posts a "find an opponent" request. The caller becomes its first participant. */
    fun createRegularGame(
        gameId: String,
        title: String,
        description: String?,
        startsAt: Instant,
        durationMinutes: Int,
        minParticipants: Int,
        maxParticipants: Int,
        tableIds: List<String>,
    ): Flow<Result<GameEvent>>

    /** Takes a seat. Fails with [ru.gohasoft.wanderingtable.core.domain.exception.NetworkException.Conflict]
     *  when the event is full, already started, or the caller is already in. */
    fun join(eventId: String): Flow<Result<GameEvent>>

    /** Frees the caller's seat. The creator cannot leave — they cancel instead. */
    fun leave(eventId: String): Flow<Result<Unit>>

    fun start(eventId: String): Flow<Result<GameEvent>>

    fun finish(eventId: String, results: List<PlayerResult>): Flow<Result<GameEvent>>

    /** Creator-only. The event stays readable with [GameEventStatus.CANCELLED]. */
    fun cancel(eventId: String): Flow<Result<GameEvent>>
}
