package ru.gohasoft.wanderingtable.data.user.mapper

import ru.gohasoft.wanderingtable.data.user.remote.dto.FavoriteGameDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserProfileDto
import ru.gohasoft.wanderingtable.data.user.remote.dto.UserStatsDto
import ru.gohasoft.wanderingtable.domain.user.model.FavoriteGame
import ru.gohasoft.wanderingtable.domain.user.model.Role
import ru.gohasoft.wanderingtable.domain.user.model.User
import ru.gohasoft.wanderingtable.domain.user.model.UserProfile
import ru.gohasoft.wanderingtable.domain.user.model.UserStats

internal fun UserProfileDto.toUserProfile(): UserProfile = UserProfile(
    user = user.toUser().copy(
        avatarUrl = avatarBase64?.takeIf { it.isNotBlank() }?.let { "data:image/jpeg;base64,$it" },
    ),
    stats = stats?.toUserStats(user.id) ?: emptyStats(user.id),
)

internal fun UserDto.toUser(): User = User(
    id = id,
    name = name,
    email = email,
    roles = roles.toRoles(),
)

private fun UserStatsDto.toUserStats(fallbackUserId: String): UserStats = UserStats(
    userId = userId.ifEmpty { fallbackUserId },
    gamesPlayed = gamesPlayed,
    wins = wins,
    draws = draws,
    losses = losses,
    favoriteGames = favoriteGames.map(FavoriteGameDto::toFavoriteGame),
)

private fun FavoriteGameDto.toFavoriteGame(): FavoriteGame = FavoriteGame(
    gameId = gameId,
    name = name,
    playedCount = playedCount,
)

private fun emptyStats(userId: String): UserStats = UserStats(
    userId = userId,
    gamesPlayed = 0,
    wins = 0,
    draws = 0,
    losses = 0,
    favoriteGames = emptyList(),
)

/** Unknown role names are dropped: the server may add roles without changing the contract. */
private fun List<String>.toRoles(): List<Role> =
    mapNotNull { name -> Role.entries.firstOrNull { it.name == name } }
