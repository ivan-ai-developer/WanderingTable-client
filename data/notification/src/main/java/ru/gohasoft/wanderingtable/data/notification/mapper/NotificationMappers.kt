package ru.gohasoft.wanderingtable.data.notification.mapper

import java.time.Instant
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationSettings
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationSettingsDbo

internal fun NotificationDbo.toNotification(): Notification {
    val notificationType = NotificationType.entries.firstOrNull { it.name == type }
        ?: NotificationType.GENERAL
    return Notification(
        id = id,
        title = title,
        message = message,
        createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
        isRead = isRead,
        type = notificationType,
        deepLink = notificationLink(notificationType, noteId, eventId, deepLink),
    )
}

internal fun Notification.toDbo(): NotificationDbo = NotificationDbo(
    id = id,
    title = title,
    message = message,
    createdAtEpochMillis = createdAt.toEpochMilli(),
    isRead = isRead,
    type = type.name,
    deepLink = deepLink?.let(DeepLinkCodec::encode),
)

internal fun NotificationSettingsDbo.toSettings(): NotificationSettings = NotificationSettings(
    pushEnabled = pushEnabled,
    opponentsMatch = opponentsMatch,
    clubNews = clubNews,
    gameReminders = gameReminders,
    watchedGameIds = watchedGameIds.toSet(),
    mutedGameIds = mutedGameIds.toSet(),
)

internal fun NotificationSettings.toDbo(): NotificationSettingsDbo = NotificationSettingsDbo(
    pushEnabled = pushEnabled,
    opponentsMatch = opponentsMatch,
    clubNews = clubNews,
    gameReminders = gameReminders,
    watchedGameIds = watchedGameIds.toList(),
    mutedGameIds = mutedGameIds.toList(),
)
