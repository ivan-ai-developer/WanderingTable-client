package ru.gohasoft.wanderingtable.data.user.local.dbo

import androidx.room.Embedded
import androidx.room.Relation

internal data class CachedProfileDbo(
    @Embedded val profile: ProfileDbo,
    @Relation(parentColumn = "userId", entityColumn = "userId")
    val roles: List<ProfileRoleDbo>,
    @Relation(parentColumn = "userId", entityColumn = "userId")
    val favoriteGames: List<FavoriteGameDbo>,
)
