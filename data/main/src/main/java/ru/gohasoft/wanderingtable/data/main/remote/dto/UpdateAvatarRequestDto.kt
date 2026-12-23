package ru.gohasoft.wanderingtable.data.main.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateAvatarRequestDto(val imageBase64: String)
