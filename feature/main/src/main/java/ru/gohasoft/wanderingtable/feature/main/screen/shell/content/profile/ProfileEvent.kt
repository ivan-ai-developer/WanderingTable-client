package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.profile

internal sealed interface ProfileEvent {
    data object OnResume : ProfileEvent
    data object OnRefresh : ProfileEvent
    data object OnNotificationSettingsClick : ProfileEvent

    /** Club managers only — the row is not rendered for anyone else. */
    data object OnClubAdminClick : ProfileEvent

    data object OnLogOutClick : ProfileEvent
    data object OnRetryClick : ProfileEvent
}
