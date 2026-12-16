package ru.gohasoft.wanderingtable.feature.main.screen.settings

internal sealed interface NotificationSettingsEffect {
    data object CheckPermissionHistory : NotificationSettingsEffect
    data object RequestPermission : NotificationSettingsEffect
    data object OpenSystemSettings : NotificationSettingsEffect
    data class OpenChannelSettings(val channelId: String) : NotificationSettingsEffect
}
