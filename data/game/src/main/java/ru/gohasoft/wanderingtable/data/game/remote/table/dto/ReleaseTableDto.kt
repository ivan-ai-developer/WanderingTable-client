package ru.gohasoft.wanderingtable.data.game.remote.table.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ReleaseTableDto(val reservationId: String, val expectedEventId: String, val confirmed: Boolean)
