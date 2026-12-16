package ru.gohasoft.wanderingtable.feature.main.screen.settings

internal sealed interface NotificationSettingsEvent {
    data object OnBackClick : NotificationSettingsEvent
    data class OnPushEnabledChanged(val enabled: Boolean) : NotificationSettingsEvent
    data class OnGameInvitesChanged(val enabled: Boolean) : NotificationSettingsEvent
    data class OnClubNewsChanged(val enabled: Boolean) : NotificationSettingsEvent
    data class OnGameRemindersChanged(val enabled: Boolean) : NotificationSettingsEvent
    data object OnAddGameClick : NotificationSettingsEvent
    data object OnGamePickerDismissed : NotificationSettingsEvent
    data class OnGamePicked(val gameId: String) : NotificationSettingsEvent
    data object OnSystemSettingsChanged : NotificationSettingsEvent
    data class OnPermissionHistoryReceived(val wasDenied: Boolean) : NotificationSettingsEvent
    data class OnPermissionResult(val granted: Boolean) : NotificationSettingsEvent
    data class OnAppSettingsReturned(val notificationsEnabled: Boolean) : NotificationSettingsEvent
    data object OnChannelSettingsDismissed : NotificationSettingsEvent
    data object OnChannelSettingsConfirmed : NotificationSettingsEvent
    data object OnPermissionSettingsDismissed : NotificationSettingsEvent
    data object OnPermissionSettingsConfirmed : NotificationSettingsEvent
    data object OnWatchedGameRemovalDismissed : NotificationSettingsEvent
    data object OnWatchedGameRemovalConfirmed : NotificationSettingsEvent
    data class OnWatchedGameChanged(val gameId: String, val enabled: Boolean) : NotificationSettingsEvent
    data class OnWatchedGameRemoved(val gameId: String) : NotificationSettingsEvent
}
