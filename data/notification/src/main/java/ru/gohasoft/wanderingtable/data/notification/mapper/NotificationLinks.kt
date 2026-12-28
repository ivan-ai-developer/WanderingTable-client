package ru.gohasoft.wanderingtable.data.notification.mapper

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec
import ru.gohasoft.wanderingtable.core.deeplink.isLinkId
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType

/** An explicit link takes precedence. Only old payloads fall back to per-type fields. */
internal fun notificationLink(
    type: NotificationType,
    noteId: String?,
    eventId: String?,
    encoded: String? = null,
): DeepLink? = when {
    encoded != null -> DeepLinkCodec.decode(encoded)
    type == NotificationType.NEWS -> noteId?.takeIf(::isLinkId)?.let(DeepLink::News)
    else -> eventId?.takeIf(::isLinkId)?.let(DeepLink::Event)
}
