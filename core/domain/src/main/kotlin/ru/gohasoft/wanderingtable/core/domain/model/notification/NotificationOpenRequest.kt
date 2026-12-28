package ru.gohasoft.wanderingtable.core.domain.model.notification

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest

data class NotificationOpenRequest(
    override val requestId: String,
    val notificationId: String,
    override val deepLink: DeepLink?,
) : DeepLinkRequest
