package ru.gohasoft.wanderingtable.data.user.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.image.ImageDataSource
import ru.gohasoft.wanderingtable.data.user.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.user.mapper.toUser
import ru.gohasoft.wanderingtable.data.user.mapper.toUserProfile
import ru.gohasoft.wanderingtable.data.user.remote.RemoteDataSource
import ru.gohasoft.wanderingtable.domain.user.model.Role
import ru.gohasoft.wanderingtable.domain.user.model.User
import ru.gohasoft.wanderingtable.domain.user.model.UserProfile
import ru.gohasoft.wanderingtable.domain.user.repository.UserRepository

/**
 * Statistics are recomputed server-side on every read, so the cached profile is a snapshot for the
 * offline case only — every fetch overwrites it, and the row is wiped on logout so the next
 * account on the device cannot see this one's numbers.
 */
internal class OfflineFirstUserRepository @Inject constructor(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource,
    private val images: ImageDataSource,
) : UserRepository {

    override fun getProfile(refresh: Boolean): Flow<Result<UserProfile>> = ResultFlow.offlineFirst(
        query = { localDataSource.getProfile() },
        fetch = { remoteDataSource.getProfile().toUserProfile() },
        saveFetchResult = { fetched, _ -> localDataSource.saveProfile(fetched) },
        shouldFetch = { cached -> refresh || cached == null },
    )

    /** PATCH /users/me answers with the account only, so the fresh profile is read back. */
    override fun updateName(name: String): Flow<Result<UserProfile>> = ResultFlow.offlineFirst(
        query = { localDataSource.getProfile() },
        fetch = {
            remoteDataSource.updateName(name)
            remoteDataSource.getProfile().toUserProfile()
        },
        saveFetchResult = { fetched, _ -> localDataSource.saveProfile(fetched) },
    )

    override fun updateAvatar(imageUri: String): Flow<Result<Unit>> = ResultFlow.onlineOnly {
        val jpeg = images.encode(imageUri, maxEdge = 512, maxBytes = 256 * 1024)
        val updated = remoteDataSource.updateAvatar(jpeg).toUserProfile()
        localDataSource.saveProfile(updated)
    }

    /** Another member's account, looked up for role management — nothing of ours to cache. */
    override fun findUserByEmail(email: String): Flow<Result<User>> =
        ResultFlow.onlineOnly { remoteDataSource.findUserByEmail(email).toUser() }

    override fun updateRoles(userId: String, roles: Set<Role>): Flow<Result<User>> =
        ResultFlow.onlineOnly {
            remoteDataSource.updateRoles(userId, roles.map(Role::name)).toUser()
        }
}
