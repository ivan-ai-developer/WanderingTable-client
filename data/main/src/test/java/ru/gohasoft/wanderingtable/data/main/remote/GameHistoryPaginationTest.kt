package ru.gohasoft.wanderingtable.data.main.remote

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.data.main.remote.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.EventDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto

class GameHistoryPaginationTest {
    @Test
    fun `only the requested finished page is loaded and schedule queries keep their defaults`() = runTest {
        val retrofit = Retrofit.Builder().baseUrl("https://example.invalid/").build()
        val calls = mutableListOf<String>()
        val api = object : EventsApi by retrofit.create(EventsApi::class.java) {
            override suspend fun getUserGames(
                userId: String,
                page: Int,
                size: Int,
                status: String?,
            ): PageDto<EventDto> {
                calls += "$userId/$page/$size/$status"
                return PageDto(page = page, size = size, totalPages = 8)
            }
        }
        val source = RemoteDataSource(
            tablesApi = retrofit.create(ClubTablesApi::class.java),
            gamesApi = retrofit.create(GamesApi::class.java),
            eventsApi = api,
            notesApi = retrofit.create(NotesApi::class.java),
            usersApi = retrofit.create(UsersApi::class.java),
            retrofit = retrofit,
        )
        source.getGameHistory("player", 2)
        assertThat(calls.single()).isEqualTo("player/2/20/FINISHED")
        source.getUserGames("player")
        assertThat(calls.last()).isEqualTo("player/0/100/null")
    }
}
