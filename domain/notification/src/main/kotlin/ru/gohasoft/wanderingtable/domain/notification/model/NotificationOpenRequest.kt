package ru.gohasoft.wanderingtable.domain.notification.model

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest

data class NotificationOpenRequest(
    override val requestId: String,
    val notificationId: String,
    override val deepLink: DeepLink?,
) : DeepLinkRequest
