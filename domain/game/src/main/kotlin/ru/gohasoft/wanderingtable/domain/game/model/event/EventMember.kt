package ru.gohasoft.wanderingtable.domain.game.model.event

data class EventMember(
    val id: String,
    val name: String,
    val wins: Int,
    val gameWins: Int,
    val gamePlays: Int,
    val hasAvatar: Boolean = false,
)
