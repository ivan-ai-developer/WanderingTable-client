package ru.gohasoft.wanderingtable.data.main.remote

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItem
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItemDbos
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItems
import ru.gohasoft.wanderingtable.data.main.mapper.toNewsItemsFromCache
import ru.gohasoft.wanderingtable.data.main.remote.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpsertNoteRequestDto

class NewsPaginationTest {
    @Test
    fun `independent component ids survive serialization and caching alongside native news`() {
        val legacy = """{"id":"n","title":"Native","content":"Body","createdAt":"2026-12-24T11:00:00Z","ownerId":"me"}"""
        val linked = legacy.dropLast(1) + ""","cardDocumentId":"club-card","detailDocumentId":"story"}"""
        val rows = listOf(
            legacy,
            linked.replace("\"club-card\"", "null"),
            linked.replace("\"story\"", "null"),
            linked,
        )
            .map { Json.decodeFromString<NoteDto>(it) }
            .toNewsItems().toNewsItemDbos().toNewsItemsFromCache()
        assertThat(rows.map { it.detailDocumentId }).containsExactly(null, "story", null, "story")
        assertThat(rows.map { it.cardDocumentId }).containsExactly(null, null, "club-card", "club-card")
        assertThat(rows.last().title).isEqualTo("Native")
        assertThat(rows.last().content).isEqualTo("Body")
    }

    @Test
    fun `covers resolve against the API base path and survive caching`() = runTest {
        val page = PageDto(content = listOf(
            note("with").copy(imageUrl = "notes/with/image?v=7"),
            note("without"),
            note("blank").copy(imageUrl = " "),
        ))
        val posts = source(FakeNotesApi(listOf(page))).getNews(0).toNewsItems()
        val cached = posts.toNewsItemDbos().toNewsItemsFromCache()

        assertThat(cached.map { it.imageUrl }).containsExactly(
            "https://example.invalid/api/notes/with/image?v=7", null, null,
        )
    }

    @Test
    fun `a saved cover uses the new revision even before a feed refresh`() = runTest {
        val api = FakeNotesApi(emptyList())
        val request = UpsertNoteRequestDto("id", "Edited", "Body", imageBase64 = "AQID")
        val saved = source(api).upsertNews(request).toNewsItem()

        assertThat(api.submitted).isEqualTo(request)
        assertThat(saved.imageUrl).isEqualTo("https://example.invalid/api/notes/id/image?v=8")
    }

    @Test
    fun `unchanged, replaced and removed covers have distinct request bodies`() {
        val edit = UpsertNoteRequestDto("id", "Edited", "Body")
        fun keys(body: UpsertNoteRequestDto) = Json.encodeToJsonElement(body).jsonObject.keys

        val textFields = setOf("id", "title", "content")
        assertThat(keys(edit)).isEqualTo(textFields)
        assertThat(keys(edit.copy(imageBase64 = "AQID"))).isEqualTo(textFields + "imageBase64")
        assertThat(keys(edit.copy(removeImage = true))).isEqualTo(textFields + "removeImage")
    }

    @Test
    fun `the feed requests just the selected page and keeps its metadata`() = runTest {
        val api = FakeNotesApi(
            listOf(
                PageDto(content = listOf(note("newest")), totalPages = 4),
                PageDto(content = listOf(note("older"), note("older")), page = 1, totalPages = 4),
            ),
        )
        val page = source(api).getNews(1)
        assertThat(page.toNewsItems().map { it.id }).containsExactly("older")
        assertThat(page.totalPages).isEqualTo(4)
        assertThat(api.requestedPages).containsExactly(1)
        assertThat(api.requestedSizes).containsExactly(20)
    }

    @Test
    fun `notification lookup stops as soon as the target is found`() = runTest {
        val api = FakeNotesApi(
            listOf(
                PageDto(content = listOf(note("newest")), page = 0, totalPages = 3),
                PageDto(content = listOf(note("middle")), page = 1, totalPages = 3),
                PageDto(content = listOf(note("old-target")), page = 2, totalPages = 3),
            ),
        )
        assertThat(source(api).findNewsItem("middle")?.id).isEqualTo("middle")
        assertThat(api.requestedPages).containsExactly(0, 1)
    }

    @Test
    fun `detail tries the cached page first and handles a shifted post`() = runTest {
        val api = FakeNotesApi(
            listOf(
                PageDto(content = listOf(note("moved")), totalPages = 2),
                PageDto(content = listOf(note("older")), page = 1, totalPages = 2),
            ),
        )
        val remote = source(api)
        assertThat(remote.findNewsItem("older", preferredPage = 1)?.id).isEqualTo("older")
        assertThat(api.requestedPages).containsExactly(1)
        assertThat(remote.findNewsItem("moved", preferredPage = 1)?.id).isEqualTo("moved")
        assertThat(api.requestedPages).containsExactly(1, 1, 0)
    }

    @Test
    fun `missing item lookup ends at the last page`() = runTest {
        val api = FakeNotesApi(listOf(PageDto(content = listOf(note("only")), totalPages = 1)))
        assertThat(source(api).findNewsItem("missing")).isNull()
        assertThat(api.requestedPages).containsExactly(0)
    }

    private fun note(id: String) = NoteDto(id, id, createdAt = "2026-11-19T09:00:00Z", ownerId = "owner")

    private fun source(notes: NotesApi): RemoteDataSource {
        // These proxies are never called. The tests exercise only the injected NotesApi fake.
        val retrofit = Retrofit.Builder().baseUrl("https://example.invalid/api/").build()
        return RemoteDataSource(
            gamesApi = retrofit.create(GamesApi::class.java),
            eventsApi = retrofit.create(EventsApi::class.java),
            tablesApi = retrofit.create(ClubTablesApi::class.java),
            notesApi = notes,
            usersApi = retrofit.create(UsersApi::class.java),
            retrofit = retrofit,
        )
    }

    private class FakeNotesApi(private val pages: List<PageDto<NoteDto>>) : NotesApi {
        val requestedPages = mutableListOf<Int>()
        val requestedSizes = mutableListOf<Int>()
        var submitted: UpsertNoteRequestDto? = null
        override suspend fun getNews(page: Int, size: Int): PageDto<NoteDto> {
            requestedPages += page
            requestedSizes += size
            return pages[page]
        }
        override suspend fun upsertNews(body: UpsertNoteRequestDto): NoteDto {
            submitted = body
            return NoteDto(
                id = requireNotNull(body.id),
                title = body.title,
                content = body.content,
                ownerId = "owner",
                createdAt = "2026-11-19T09:00:00Z",
                imageUrl = "notes/${body.id}/image?v=8",
            )
        }
        override suspend fun deleteNews(id: String): Unit = error("Unexpected deletion")
    }
}
