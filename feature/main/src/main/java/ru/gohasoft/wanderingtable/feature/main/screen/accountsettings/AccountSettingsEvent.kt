package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

internal sealed interface AccountSettingsEvent {
    data object OnBackClick : AccountSettingsEvent
    data class OnPhotoPicked(val uri: String) : AccountSettingsEvent
    data class OnCurrentPasswordChanged(val value: String) : AccountSettingsEvent
    data class OnNewPasswordChanged(val value: String) : AccountSettingsEvent
    data class OnConfirmationChanged(val value: String) : AccountSettingsEvent
    data object OnChangePasswordClick : AccountSettingsEvent
    data object OnDeleteClick : AccountSettingsEvent
    data object OnDeleteDismissed : AccountSettingsEvent
    data object OnDeleteConfirmed : AccountSettingsEvent
}
