package ru.gohasoft.wanderingtable.data.auth.remote.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import ru.gohasoft.wanderingtable.core.network.SkipBodyLogging
import ru.gohasoft.wanderingtable.data.auth.remote.dto.ChangePasswordRequestDto
import ru.gohasoft.wanderingtable.data.auth.remote.dto.UserProfileDto

/** Authenticated account operations. A 401 triggers transparent token refresh. */
internal interface SessionApi {

    @GET("users/me")
    @SkipBodyLogging
    suspend fun me(): UserProfileDto

    @PATCH("users/me/password")
    @SkipBodyLogging
    suspend fun changePassword(@Body body: ChangePasswordRequestDto)

    @DELETE("users/me")
    suspend fun deleteAccount()
}
