package ru.gohasoft.wanderingtable.data.user.mapper

import ru.gohasoft.wanderingtable.data.user.local.dbo.CachedProfileDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.FavoriteGameDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileDbo
import ru.gohasoft.wanderingtable.data.user.local.dbo.ProfileRoleDbo
import ru.gohasoft.wanderingtable.domain.user.model.FavoriteGame
import ru.gohasoft.wanderingtable.domain.user.model.Role
import ru.gohasoft.wanderingtable.domain.user.model.User
import ru.gohasoft.wanderingtable.domain.user.model.UserProfile
import ru.gohasoft.wanderingtable.domain.user.model.UserStats

internal fun UserProfile.toCachedProfileDbo() = CachedProfileDbo(
    profile = ProfileDbo(
        userId = user.id,
        name = user.name,
        email = user.email,
        avatarUrl = user.avatarUrl,
        gamesPlayed = stats.gamesPlayed,
        wins = stats.wins,
        draws = stats.draws,
        losses = stats.losses,
    ),
    roles = user.roles.distinct().mapIndexed { index, role ->
        ProfileRoleDbo(user.id, role.name, index)
    },
    favoriteGames = stats.favoriteGames.distinctBy { it.gameId }.mapIndexed { index, game ->
        FavoriteGameDbo(user.id, game.gameId, game.name, game.playedCount, index)
    },
)

internal fun CachedProfileDbo.toUserProfile() = UserProfile(
    user = User(
        id = profile.userId,
        name = profile.name,
        email = profile.email,
        avatarUrl = profile.avatarUrl,
        roles = roles.sortedBy { it.position }.mapNotNull { row ->
            Role.entries.firstOrNull { it.name == row.role }
        },
    ),
    stats = UserStats(
        userId = profile.userId,
        gamesPlayed = profile.gamesPlayed,
        wins = profile.wins,
        draws = profile.draws,
        losses = profile.losses,
        favoriteGames = favoriteGames.sortedBy { it.position }.map {
            FavoriteGame(it.gameId, it.name, it.playedCount)
        },
    ),
)
