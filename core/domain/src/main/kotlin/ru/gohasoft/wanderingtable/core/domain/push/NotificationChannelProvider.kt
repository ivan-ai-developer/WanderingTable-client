package ru.gohasoft.wanderingtable.core.domain.push

/** Reads Android notification settings and ensures watched games have a channel. */
interface NotificationChannelProvider {
    fun getSettings(watchedGames: Map<String, String>): NotificationChannelSettings
}

data class NotificationChannelStatus(
    val id: String,
    val name: String,
    val enabled: Boolean,
)

data class NotificationChannelSettings(
    val notificationsEnabled: Boolean,
    val clubNews: NotificationChannelStatus,
    val gameReminders: NotificationChannelStatus,
    val opponents: NotificationChannelStatus,
    val games: Map<String, NotificationChannelStatus>,
)
