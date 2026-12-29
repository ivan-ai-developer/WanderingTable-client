package ru.gohasoft.wanderingtable.data.game.remote.table.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class MaintenanceDto(val startsAt: String, val endsAt: String?)
