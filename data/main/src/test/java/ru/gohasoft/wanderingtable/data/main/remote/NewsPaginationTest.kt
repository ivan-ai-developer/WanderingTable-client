package ru.gohasoft.wanderingtable.data.main.remote

import assertk.assertThat
import assertk.assertions.containsExactly
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpsertNoteRequestDto

class NewsPaginationTest {
    @Test
    fun `news beyond the first page is available for notification details`() = runTest {
        val api = FakeNotesApi(
            listOf(
                PageDto(content = listOf(note("newest")), page = 0, totalPages = 3),
                PageDto(content = listOf(note("middle")), page = 1, totalPages = 3),
                PageDto(content = listOf(note("old-target")), page = 2, totalPages = 3),
            ),
        )
        assertThat(source(api).getNews().map { it.id }).containsExactly("newest", "middle", "old-target")
        assertThat(api.requestedPages).containsExactly(0, 1, 2)
    }

    @Test
    fun `a single news page needs no extra requests`() = runTest {
        val api = FakeNotesApi(listOf(PageDto(content = listOf(note("only")), totalPages = 1)))
        assertThat(source(api).getNews().map { it.id }).containsExactly("only")
        assertThat(api.requestedPages).containsExactly(0)
    }

    private fun note(id: String) = NoteDto(id, id, createdAt = "2026-11-19T09:00:00Z", ownerId = "owner")

    private fun source(notes: NotesApi): RemoteDataSource {
        // These proxies are never called. The tests exercise only the injected NotesApi fake.
        val retrofit = Retrofit.Builder().baseUrl("https://example.invalid/").build()
        return RemoteDataSource(
            gamesApi = retrofit.create(GamesApi::class.java),
            eventsApi = retrofit.create(EventsApi::class.java),
            notesApi = notes,
            usersApi = retrofit.create(UsersApi::class.java),
        )
    }

    private class FakeNotesApi(private val pages: List<PageDto<NoteDto>>) : NotesApi {
        val requestedPages = mutableListOf<Int>()
        override suspend fun getNews(page: Int, size: Int): PageDto<NoteDto> {
            requestedPages += page
            return pages[page]
        }
        override suspend fun upsertNews(body: UpsertNoteRequestDto): NoteDto = error("Unexpected write")
        override suspend fun deleteNews(id: String): Unit = error("Unexpected deletion")
    }
}
