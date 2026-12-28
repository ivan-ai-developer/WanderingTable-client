package ru.gohasoft.wanderingtable.data.notification.local.dbo

import kotlinx.serialization.Serializable

/** One stored feed entry. [type] keeps the raw name so an unknown push kind is not lost on write. */
@Serializable
internal data class NotificationDbo(
    val id: String,
    val title: String,
    val message: String,
    val createdAtEpochMillis: Long,
    val isRead: Boolean,
    val type: String,
    val noteId: String? = null,
    val eventId: String? = null,
    val deepLink: String? = null,
)
