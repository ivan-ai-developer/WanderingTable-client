package ru.gohasoft.wanderingtable.data.user.remote

import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.data.user.remote.api.UsersApi
import ru.gohasoft.wanderingtable.data.user.remote.dto.UpdateAvatarRequestDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UpdateNameRequestDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UpdateRolesRequestDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserProfileDto

internal class RemoteDataSource @Inject constructor(
    private val usersApi: UsersApi,
) {
    suspend fun getProfile(): UserProfileDto = withErrorHandling { usersApi.me() }

    suspend fun updateAvatar(imageBase64: String): UserProfileDto =
        withErrorHandling { usersApi.updateAvatar(UpdateAvatarRequestDto(imageBase64)) }

    suspend fun updateName(name: String) = withErrorHandling { usersApi.updateName(UpdateNameRequestDto(name)) }

    suspend fun findUserByEmail(email: String): UserDto =
        withErrorHandling { usersApi.findByEmail(email.trim()) }

    suspend fun updateRoles(userId: String, roles: List<String>): UserDto =
        withErrorHandling { usersApi.updateRoles(userId, UpdateRolesRequestDto(roles)) }
}
