package ru.gohasoft.wanderingtable.data.auth.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal class ChangePasswordRequestDto(
    val currentPassword: String,
    val newPassword: String,
)
