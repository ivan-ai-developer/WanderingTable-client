package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

internal data class AccountSettingsState(
    val initials: String = "?",
    val name: String = "",
    val avatarUrl: String? = null,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmation: String = "",
    val currentPasswordError: TextResource? = null,
    val newPasswordError: TextResource? = null,
    val confirmationError: TextResource? = null,
    val confirmDeletion: Boolean = false,
    val pending: AccountOperation? = null,
) {
    val isBusy: Boolean get() = pending != null
}
