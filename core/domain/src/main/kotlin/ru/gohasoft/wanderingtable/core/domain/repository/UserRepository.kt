package ru.gohasoft.wanderingtable.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.user.Role
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.domain.model.user.UserProfile

interface UserRepository {

    /** Observe the profile, optionally reusing an existing snapshot without another refresh. */
    fun getProfile(refresh: Boolean = true): Flow<Result<UserProfile>>

    fun updateName(name: String): Flow<Result<UserProfile>>

    /** Uploads the selected photo and replaces the locally cached profile on success. */
    fun updateAvatar(imageUri: String): Flow<Result<Unit>>

    /**
     * Finds a club member by email. Club-manager only; fails with
     * [ru.gohasoft.wanderingtable.core.domain.exception.NetworkException.NotFound] when no
     * account uses that address.
     *
     * The returned [User] carries its current [Role]s, which [updateRoles] needs — see there.
     */
    fun findUserByEmail(email: String): Flow<Result<User>>

    /**
     * Club-manager only. **Replaces** the member's whole role set rather than adding to it, so
     * callers must pass the union of the current roles and the new one — read them from
     * [findUserByEmail] or [getProfile] first. `PLAYER` is re-added by the server regardless.
     *
     * A manager may target themselves; that is how they grant themselves `GAME_CREATOR` or
     * `NEWS_CREATOR`, since holding `CLUB_MANAGER` alone grants neither.
     */
    fun updateRoles(userId: String, roles: Set<Role>): Flow<Result<User>>
}
