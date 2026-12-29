package ru.gohasoft.wanderingtable.data.notification.local.dbo


internal data class NotificationSettingsDbo(
    val pushEnabled: Boolean = true,
    val opponentsMatch: Boolean = true,
    val clubNews: Boolean = true,
    val gameReminders: Boolean = true,
    val mutedGameIds: Set<String> = emptySet(),
    val watchedGameIds: Set<String> = emptySet(),
)
