package ru.gohasoft.wanderingtable.data.main.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorResult
import ru.gohasoft.wanderingtable.data.main.local.db.MainDatabase
import ru.gohasoft.wanderingtable.data.main.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.data.main.remote.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.EventDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.repository.OfflineFirstGameEventRepository

class GameHistoryCacheTest {
    @Test
    fun offlineHistoryKeepsPageBoundariesAndIsClearedOnLogout() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, MainDatabase::class.java).build()
        try {
            val local = LocalDataSource(
                database.tableScheduleDao(), database.gameDao(), database.gameEventDao(),
                database.newsDao(), database.profileDao(),
            )
            val retrofit = Retrofit.Builder().baseUrl("https://example.invalid/").build()
            var offline = false
            val api = object : EventsApi by retrofit.create(EventsApi::class.java) {
                override suspend fun getUserGames(
                    userId: String,
                    page: Int,
                    size: Int,
                    status: String?,
                ): PageDto<EventDto> {
                    if (offline) throw NetworkException.NoInternet()
                    val event = EventDto(
                        id = "game-$page", type = "REGULAR_GAME", title = "Chess",
                        gameId = "chess", creatorId = userId, status = requireNotNull(status),
                        createdAt = "2026-12-01T10:00:00Z",
                    )
                    return PageDto(content = listOf(event), page = page, size = size, totalPages = 2)
                }
            }
            val remote = RemoteDataSource(
                tablesApi = retrofit.create(ClubTablesApi::class.java),
                gamesApi = retrofit.create(GamesApi::class.java),
                eventsApi = api,
                notesApi = retrofit.create(NotesApi::class.java),
                usersApi = retrofit.create(UsersApi::class.java),
                retrofit = retrofit,
            )
            val repository = OfflineFirstGameEventRepository(remote, local)
            suspend fun load(page: Int, user: String = "alice") =
                repository.getGameHistory(user, page).firstSuccessOrErrorResult()

            assertEquals(1, load(0)?.data?.nextPage)
            assertEquals("game-1", load(1)?.data?.games?.single()?.id)
            offline = true
            val cached = load(0)
            assertTrue(cached is Result.Error)
            assertEquals("game-0", cached?.data?.games?.single()?.id)
            assertEquals(1, cached?.data?.nextPage)
            assertNull(load(1)?.data?.nextPage)
            assertNull(load(0, "bob")?.data)
            local.clear()
            assertNull(load(0)?.data)
            assertNull(load(1)?.data)
        } finally {
            database.close()
        }
    }
}
