package ru.gohasoft.wanderingtable.data.main.remote.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import ru.gohasoft.wanderingtable.core.network.SkipBodyLogging
import ru.gohasoft.wanderingtable.data.main.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpsertNoteRequestDto

internal const val NEWS_PAGE_SIZE = 20

/**
 * Club news. `GET /notes` is public, but it is served by the authenticated client anyway — the
 * feed is only ever read from inside the app, and one client keeps the wiring simple.
 */
internal interface NotesApi {

    @GET("notes")
    suspend fun getNews(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = NEWS_PAGE_SIZE,
    ): PageDto<NoteDto>

    /** NEWS_CREATOR can publish. The author or a CLUB_MANAGER can edit an existing post. */
    @POST("notes")
    @SkipBodyLogging
    suspend fun upsertNews(@Body body: UpsertNoteRequestDto): NoteDto

    @DELETE("notes/{id}")
    suspend fun deleteNews(@Path("id") id: String)
}
