package ru.gohasoft.wanderingtable.data.game.local

import androidx.room.withTransaction
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.game.local.db.GameDatabase
import ru.gohasoft.wanderingtable.data.game.local.history.dbo.HistorySnapshot
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleSnapshot
import ru.gohasoft.wanderingtable.data.game.local.table.dbo.ScheduleWindowDbo
import ru.gohasoft.wanderingtable.data.game.mapper.catalog.toGameDbos
import ru.gohasoft.wanderingtable.data.game.mapper.catalog.toGameOrNull
import ru.gohasoft.wanderingtable.data.game.mapper.catalog.toGamesFromCache
import ru.gohasoft.wanderingtable.data.game.mapper.event.toGameEventDbo
import ru.gohasoft.wanderingtable.data.game.mapper.event.toGameEventsFromCache
import ru.gohasoft.wanderingtable.data.game.mapper.history.toPage
import ru.gohasoft.wanderingtable.data.game.mapper.table.toScheduleTable
import ru.gohasoft.wanderingtable.data.game.mapper.table.toTable
import ru.gohasoft.wanderingtable.domain.game.model.catalog.Game
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent
import ru.gohasoft.wanderingtable.domain.game.model.table.ClubTable

@Singleton
internal class LocalDataSource @Inject constructor(
    private val database: GameDatabase,
) : CacheCleaner {
    private val gameDao = database.gameDao()
    private val gameEventDao = database.gameEventDao()
    private val historyDao = database.historyDao()
    private val scheduleDao = database.scheduleDao()

    fun getGames(query: String?): Flow<List<Game>> =
        gameDao.observeGames(query.orEmpty()).map { it.toGamesFromCache() }

    fun getGame(gameId: String): Flow<Game?> =
        gameDao.observeGame(gameId).map { it?.toGameOrNull() }

    /** The catalogue is fetched whole, so storing it replaces it whole — deletions included. */
    suspend fun saveGames(games: List<Game>) = gameDao.replaceAll(games.toGameDbos())

    /** For a single game read back on its own: it must not wipe the rest of the catalogue. */
    suspend fun upsertGames(games: List<Game>) = gameDao.insertAll(games.toGameDbos())

    fun getEvents(scope: String): Flow<List<GameEvent>> =
        gameEventDao.observeEvents(scope).map { it.toGameEventsFromCache() }

    suspend fun getCachedEventIds(scope: String): List<String> =
        gameEventDao.getEventIds(scope)

    suspend fun saveEvents(scope: String, events: List<GameEvent>, knownIds: List<String>) =
        gameEventDao.replaceScope(scope, events.map(GameEvent::toGameEventDbo), knownIds)

    suspend fun cacheUpdatedEvent(event: GameEvent) =
        gameEventDao.updateEvent(event.toGameEventDbo())

    suspend fun cacheCreatedEvent(event: GameEvent) = gameEventDao.insertCreatedEvent(
        event = event.toGameEventDbo(),
        scopes = listOf(clubScope(null), clubScope(event.status.name), userScope(event.creatorId)),
    )

    fun history(userId: String, page: Int) = historyDao.observe(userId, page).map { it?.toPage() }

    suspend fun saveHistory(snapshot: HistorySnapshot) = historyDao.replace(snapshot)

    fun tables(start: Instant, end: Instant) = scheduleDao.observe(start.toString(), end.toString()).map { window ->
        window?.tables?.sortedBy { it.row.position }?.map { it.toTable() }
    }

    suspend fun saveTables(start: Instant, end: Instant, tables: List<ClubTable>) {
        scheduleDao.replace(
            ScheduleSnapshot(
                row = ScheduleWindowDbo(start.toString(), end.toString()),
                tables = tables.mapIndexed { index, table -> table.toScheduleTable(index) },
            )
        )
    }

    override suspend fun clear() = database.withTransaction {
        historyDao.deleteAll()
        scheduleDao.deleteAll()
        gameEventDao.deleteAll()
        gameDao.deleteAll()
    }

    companion object {
        /**
         * A cached list is keyed by the query that produced it, not just by entity: the club
         * schedule and the user's own plays overlap, and a refresh of one must not delete the
         * other's rows.
         */
        fun clubScope(status: String?): String = "club:${status ?: "all"}"

        fun userScope(userId: String): String = "user:$userId"
    }
}
