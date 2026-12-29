package ru.gohasoft.wanderingtable.feature.main.screen.settings

import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelStatus

internal data class ChannelSettingsDialogUi(
    val channel: NotificationChannelStatus,
    val enable: Boolean,
)
