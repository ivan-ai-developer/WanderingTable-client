package ru.gohasoft.wanderingtable.domain.notification.push

data class NotificationChannelStatus(
    val id: String,
    val name: String,
    val enabled: Boolean,
)
