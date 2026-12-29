package ru.gohasoft.wanderingtable.data.game.remote

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.game.remote.catalog.api.GamesApi
import ru.gohasoft.wanderingtable.data.game.remote.event.api.EventsApi
import ru.gohasoft.wanderingtable.data.game.remote.event.dto.EventDto
import ru.gohasoft.wanderingtable.data.game.remote.table.api.ClubTablesApi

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
            gamesApi = retrofit.create(GamesApi::class.java),
            eventsApi = api,
            tablesApi = retrofit.create(ClubTablesApi::class.java),
        )
        source.getGameHistory("player", 2)
        assertThat(calls.single()).isEqualTo("player/2/20/FINISHED")
        source.getUserGames("player")
        assertThat(calls.last()).isEqualTo("player/0/100/null")
    }
}
