package ru.gohasoft.wanderingtable.domain.user.model

data class FavoriteGame(
    val gameId: String,
    val name: String,
    val playedCount: Int,
)
