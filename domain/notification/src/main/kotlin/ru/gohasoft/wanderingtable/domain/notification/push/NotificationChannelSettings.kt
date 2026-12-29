package ru.gohasoft.wanderingtable.domain.notification.push

data class NotificationChannelSettings(
    val notificationsEnabled: Boolean,
    val clubNews: NotificationChannelStatus,
    val gameReminders: NotificationChannelStatus,
    val opponents: NotificationChannelStatus,
    val games: Map<String, NotificationChannelStatus>,
)
