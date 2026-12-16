package ru.gohasoft.wanderingtable.feature.main.screen.settings

import ru.gohasoft.wanderingtable.core.domain.push.NotificationChannelStatus

internal data class ChannelSettingsDialogUi(
    val channel: NotificationChannelStatus,
    val enable: Boolean,
)

internal data class NotificationSettingsState(
    val isLoading: Boolean = true,
    val pushEnabled: Boolean = true,
    val canPostNotifications: Boolean = false,
    val gameInvites: Boolean = true,
    val clubNews: Boolean = true,
    val gameReminders: Boolean = true,
    val watchedGames: List<WatchedGameUi> = emptyList(),
    /** Catalogue entries not yet watched — what the picker offers. */
    val pickableGames: List<WatchedGameUi> = emptyList(),
    val isGamePickerVisible: Boolean = false,
    val mutedGameIds: Set<String> = emptySet(),
    val gamePendingRemoval: WatchedGameUi? = null,
    val isPermissionSettingsDialogVisible: Boolean = false,
    val channelSettingsDialog: ChannelSettingsDialogUi? = null,
)
