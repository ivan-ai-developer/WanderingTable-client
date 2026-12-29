package ru.gohasoft.wanderingtable.data.game.remote.event.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class EventMemberDto(
    val id: String,
    val name: String,
    val wins: Int,
    val gameWins: Int,
    val gamePlays: Int,
    val hasAvatar: Boolean = false,
)
