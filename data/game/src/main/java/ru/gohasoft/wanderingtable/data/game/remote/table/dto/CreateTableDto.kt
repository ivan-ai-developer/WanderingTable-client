package ru.gohasoft.wanderingtable.data.game.remote.table.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateTableDto(val name: String, val description: String)
