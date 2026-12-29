package ru.gohasoft.wanderingtable.domain.notification.push

/** Reads Android notification settings and ensures watched games have a channel. */
interface NotificationChannelProvider {
    fun getSettings(watchedGames: Map<String, String>): NotificationChannelSettings
}
