package ru.gohasoft.wanderingtable.data.user.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class UpdateAvatarRequestDto(val imageBase64: String)
