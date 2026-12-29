package ru.gohasoft.wanderingtable.data.user.local.dbo

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "favorite_games",
    primaryKeys = ["userId", "gameId"],
    foreignKeys = [ForeignKey(
        entity = ProfileDbo::class,
        parentColumns = ["userId"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
internal data class FavoriteGameDbo(
    val userId: String,
    val gameId: String,
    val name: String,
    val playedCount: Int,
    val position: Int,
)
