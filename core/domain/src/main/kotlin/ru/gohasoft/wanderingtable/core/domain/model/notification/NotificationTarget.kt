package ru.gohasoft.wanderingtable.core.domain.model.notification

sealed interface NotificationTarget {
    data class News(val noteId: String) : NotificationTarget
    data class Event(val eventId: String) : NotificationTarget

    companion object {
        fun fromIds(
            type: NotificationType,
            noteId: String?,
            eventId: String?
        ): NotificationTarget? {
            return when {
                type == NotificationType.NEWS ->
                    noteId?.takeIf(String::isNotBlank)?.let(::News)
                else ->
                    eventId?.takeIf(String::isNotBlank)?.let(::Event)
            }
        }
    }
}

/** A distinct tap request survives activity recreation until authenticated navigation is ready. */
data class NotificationOpenRequest(
    val requestId: String,
    val notificationId: String,
    val target: NotificationTarget?,
)
