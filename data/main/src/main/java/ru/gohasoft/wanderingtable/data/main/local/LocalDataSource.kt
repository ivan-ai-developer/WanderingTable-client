package ru.gohasoft.wanderingtable.data.main.local

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEvent
import ru.gohasoft.wanderingtable.core.domain.model.game.Game
import ru.gohasoft.wanderingtable.core.domain.model.news.NewsItem
import ru.gohasoft.wanderingtable.core.domain.model.user.UserProfile
import ru.gohasoft.wanderingtable.data.main.local.db.dao.GameDao
import ru.gohasoft.wanderingtable.data.main.local.db.dao.GameEventDao
import ru.gohasoft.wanderingtable.data.main.local.db.dao.NewsDao
import ru.gohasoft.wanderingtable.data.main.local.db.dao.ProfileDao
import ru.gohasoft.wanderingtable.data.main.local.db.dao.TableScheduleDao
import ru.gohasoft.wanderingtable.data.main.local.db.dao.TableScheduleDbo
import ru.gohasoft.wanderingtable.data.main.mapper.toCachedProfileDbo
import ru.gohasoft.wanderingtable.data.main.mapper.toGameDbos
import ru.gohasoft.wanderingtable.data.main.mapper.toGameEventDbo
import ru.gohasoft.wanderingtable.data.main.mapper.toGameEventsFromCache
import ru.gohasoft.wanderingtable.data.main.mapper.toGameOrNull
import ru.gohasoft.wanderingtable.data.main.mapper.toGamesFromCache
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItem
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItemDbo
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItemDbos
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItemsFromCache
import ru.gohasoft.wanderingtable.data.main.mapper.toUserProfile

/** Local cache of the main feature server data. */
internal class LocalDataSource @Inject constructor(
    private val schedules: TableScheduleDao,
    private val gameDao: GameDao,
    private val gameEventDao: GameEventDao,
    private val newsDao: NewsDao,
    private val profileDao: ProfileDao,
) : CacheCleaner {

    // --- Cached server data (Room) -------------------------------------------------------

    fun observeSchedule(scope: String) = schedules.observe(scope)

    suspend fun saveSchedule(scope: String, payload: String) =
        schedules.save(TableScheduleDbo(scope, payload))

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

    fun getNews(): Flow<List<NewsItem>> = newsDao.observeNews().map { it.toNewsItemsFromCache() }

    fun getNewsItem(newsId: String): Flow<NewsItem?> =
        newsDao.observeNewsItem(newsId).map { it?.toNewsItem() }

    suspend fun saveNewsPage(news: List<NewsItem>, offset: Int) {
        val rows = news.toNewsItemDbos(offset)
        if (offset == 0) newsDao.replaceAll(rows) else newsDao.append(rows)
    }

    suspend fun newsPosition(id: String): Int? = newsDao.feedPosition(id)

    suspend fun saveNewsItem(post: NewsItem, prepend: Boolean) =
        newsDao.upsert(post.toNewsItemDbo(position = 0), prepend)

    suspend fun deleteNewsItem(id: String) = newsDao.delete(id)

    fun getProfile(): Flow<UserProfile?> = profileDao.observeProfile().map { it?.toUserProfile() }

    suspend fun saveProfile(profile: UserProfile) = profileDao.save(profile.toCachedProfileDbo())

    override suspend fun clear() {
        profileDao.deleteAll()
        gameEventDao.deleteAll()
        newsDao.deleteAll()
        schedules.deleteAll()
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
