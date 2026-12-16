package ru.gohasoft.wanderingtable.data.notification.local.dbo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class NotificationSettingsDbo(
    val pushEnabled: Boolean = true,
    @SerialName("gameInvites")
    val opponentsMatch: Boolean = true,
    val clubNews: Boolean = true,
    val gameReminders: Boolean = true,
    val mutedGameIds: List<String> = emptyList(),
    val watchedGameIds: List<String> = emptyList(),
)
