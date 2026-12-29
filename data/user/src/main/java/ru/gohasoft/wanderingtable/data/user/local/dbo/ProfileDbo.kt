package ru.gohasoft.wanderingtable.data.user.local.dbo

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
internal data class ProfileDbo(
    @PrimaryKey val userId: String,
    val name: String,
    val email: String,
    val avatarUrl: String?,
    val gamesPlayed: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
)
