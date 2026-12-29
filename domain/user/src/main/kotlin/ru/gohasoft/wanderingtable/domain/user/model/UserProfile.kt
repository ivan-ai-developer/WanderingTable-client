package ru.gohasoft.wanderingtable.domain.user.model

/** What `GET /users/me` returns: the account and its statistics in one shot. */
data class UserProfile(
    val user: User,
    val stats: UserStats,
)
