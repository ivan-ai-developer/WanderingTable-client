package ru.gohasoft.wanderingtable.data.news.remote

import javax.inject.Inject
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.network.di.AuthenticatedClient
import ru.gohasoft.wanderingtable.core.network.dto.PageDto
import ru.gohasoft.wanderingtable.data.news.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.news.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.news.remote.dto.UpsertNoteRequestDto

internal class RemoteDataSource @Inject constructor(
    private val notesApi: NotesApi,
    @AuthenticatedClient retrofit: Retrofit,
) {
    private val baseUrl = retrofit.baseUrl()

    suspend fun getNews(page: Int): PageDto<NoteDto> = withErrorHandling {
        val response = notesApi.getNews(page = page)
        response.copy(content = response.content.distinctBy(NoteDto::id).map { it.resolveImageUrl() })
    }

    /** A notification may reference a post outside the loaded feed. Its cached page is only a hint. */
    suspend fun findNewsItem(id: String, preferredPage: Int = 0): NoteDto? {
        val preferred = getNews(preferredPage)
        preferred.content.firstOrNull { it.id == id }?.let { return it }
        for (page in 0 until preferred.totalPages) {
            if (page == preferredPage) continue
            val response = getNews(page)
            response.content.firstOrNull { it.id == id }?.let { return it }
            if (response.content.isEmpty() || page + 1 >= response.totalPages) break
        }
        return null
    }

    suspend fun upsertNews(body: UpsertNoteRequestDto): NoteDto =
        withErrorHandling { notesApi.upsertNews(body).resolveImageUrl() }

    private fun NoteDto.resolveImageUrl(): NoteDto {
        val path = imageUrl?.takeIf(String::isNotBlank) ?: return copy(imageUrl = null)
        return copy(imageUrl = baseUrl.resolve(path)?.toString())
    }

    suspend fun deleteNews(newsId: String) = withErrorHandling { notesApi.deleteNews(newsId) }

}
