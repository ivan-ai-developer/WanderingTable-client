package ru.gohasoft.wanderingtable.data.main.remote

import javax.inject.Inject
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.network.di.AuthenticatedClient
import ru.gohasoft.wanderingtable.data.main.remote.dto.CreateTableDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.MaintenanceDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.ReleaseTableDto
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.domain.model.event.GameEventStatus
import ru.gohasoft.wanderingtable.data.main.remote.api.ClubTablesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.EventsApi
import ru.gohasoft.wanderingtable.data.main.remote.api.GamesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.HISTORY_PAGE_SIZE
import ru.gohasoft.wanderingtable.data.main.remote.api.NotesApi
import ru.gohasoft.wanderingtable.data.main.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.main.remote.dto.CreateGameRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.CreateRegularGameRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.EventDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.FinishGameDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.GameDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.NoteDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.PageDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpdateAvatarRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpdateNameRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpdateRolesRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UpsertNoteRequestDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UserDto
import ru.gohasoft.wanderingtable.data.main.remote.dto.UserProfileDto

/**
 * The one place the main feature talks to the server. Every call goes through
 * [withErrorHandling], so callers above see `AppException`s rather than Retrofit or OkHttp types.
 */
internal class RemoteDataSource @Inject constructor(
    private val tablesApi: ClubTablesApi,
    private val gamesApi: GamesApi,
    private val eventsApi: EventsApi,
    private val notesApi: NotesApi,
    private val usersApi: UsersApi,
    @AuthenticatedClient retrofit: Retrofit,
) {
    private val baseUrl = retrofit.baseUrl()

    suspend fun getTables(freeOnly: Boolean, start: String, end: String) =
        withErrorHandling { tablesApi.getTables(freeOnly, start, end) }

    suspend fun createTable(body: CreateTableDto) = withErrorHandling { tablesApi.create(body) }

    suspend fun deleteTable(id: String) = withErrorHandling { tablesApi.delete(id) }

    suspend fun maintainTable(id: String, body: MaintenanceDto) =
        withErrorHandling { tablesApi.maintain(id, body) }

    suspend fun releaseTable(id: String, body: ReleaseTableDto) = withErrorHandling { tablesApi.release(id, body) }

    suspend fun getGames(query: String?): PageDto<GameDto> =
        withErrorHandling { gamesApi.getGames(name = query?.takeIf(String::isNotBlank)) }

    suspend fun getGame(gameId: String): GameDto = withErrorHandling { gamesApi.getGame(gameId) }

    suspend fun createGame(body: CreateGameRequestDto): GameDto =
        withErrorHandling { gamesApi.createGame(body) }

    suspend fun getEvents(status: String?): PageDto<EventDto> =
        withErrorHandling { eventsApi.getEvents(status = status) }

    suspend fun getEvent(eventId: String): EventDto = withErrorHandling { eventsApi.getEvent(eventId) }

    suspend fun getMemberAvatar(eventId: String, userId: String): ByteArray = withErrorHandling {
        eventsApi.getMemberAvatar(eventId, userId).use { it.bytes() }
    }

    suspend fun getUserGames(userId: String): PageDto<EventDto> =
        withErrorHandling { eventsApi.getUserGames(userId) }

    suspend fun getGameHistory(userId: String, page: Int): PageDto<EventDto> = withErrorHandling {
        eventsApi.getUserGames(
            userId = userId,
            page = page,
            size = HISTORY_PAGE_SIZE,
            status = GameEventStatus.FINISHED.name,
        )
    }

    suspend fun createRegularGame(body: CreateRegularGameRequestDto): EventDto =
        withErrorHandling { eventsApi.createRegularGame(body) }

    suspend fun joinEvent(eventId: String): EventDto = withErrorHandling { eventsApi.join(eventId) }

    suspend fun leaveEvent(eventId: String) = withErrorHandling { eventsApi.leave(eventId) }

    suspend fun startEvent(eventId: String): EventDto = withErrorHandling { eventsApi.start(eventId) }

    suspend fun finishEvent(eventId: String, body: FinishGameDto): EventDto =
        withErrorHandling { eventsApi.finish(eventId, body).event }

    suspend fun cancelEvent(eventId: String): EventDto = withErrorHandling { eventsApi.cancel(eventId) }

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

    suspend fun getProfile(): UserProfileDto = withErrorHandling { usersApi.me() }

    suspend fun updateAvatar(imageBase64: String): UserProfileDto =
        withErrorHandling { usersApi.updateAvatar(UpdateAvatarRequestDto(imageBase64)) }

    suspend fun updateName(name: String) = withErrorHandling { usersApi.updateName(UpdateNameRequestDto(name)) }

    suspend fun findUserByEmail(email: String): UserDto =
        withErrorHandling { usersApi.findByEmail(email.trim()) }

    suspend fun updateRoles(userId: String, roles: List<String>): UserDto =
        withErrorHandling { usersApi.updateRoles(userId, UpdateRolesRequestDto(roles)) }
}
