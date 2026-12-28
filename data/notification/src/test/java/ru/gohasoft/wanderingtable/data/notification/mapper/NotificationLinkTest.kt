package ru.gohasoft.wanderingtable.data.notification.mapper

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo

class NotificationLinkTest {
    @Test
    fun `stored legacy ids still open and invalid explicit links never guess a route`() {
        val row = NotificationDbo("old", "Title", "Text", 0, false, "NEWS", noteId = "n1")
        assertThat(row.toNotification().deepLink).isEqualTo(DeepLink.News("n1"))
        assertThat(row.copy(deepLink = "invalid").toNotification().deepLink).isNull()
        assertThat(row.copy(deepLink = "wanderingtable://events/e1").toNotification().deepLink)
            .isEqualTo(DeepLink.Event("e1"))
    }

    @Test
    fun `legacy rows without destination remain readable`() {
        val stored = Json.decodeFromString<NotificationDbo>(
            """{"id":"old","title":"News","message":"Old news","createdAtEpochMillis":0,"isRead":false,"type":"NEWS"}"""
        )
        assertThat(stored.toNotification().deepLink).isNull()
    }

    @ParameterizedTest
    @EnumSource(NotificationType::class)
    fun `every push kind retains its destination through storage`(type: NotificationType) {
        val target = if (type == NotificationType.NEWS) DeepLink.News("n1")
        else DeepLink.Event("e1")
        val notification = Notification("push", "Title", "Body", Instant.EPOCH, false, type, target)
        val stored = Json.encodeToString(notification.toDbo())
        assertThat(Json.decodeFromString<NotificationDbo>(stored).toNotification())
            .isEqualTo(notification)
    }

    @Test
    fun `news uses the note id and other pushes use the event id`() {
        assertThat(notificationLink(NotificationType.NEWS, "note", "event"))
            .isEqualTo(DeepLink.News("note"))
        assertThat(notificationLink(NotificationType.OPPONENT_FOUND, "note", "event"))
            .isEqualTo(DeepLink.Event("event"))
    }

    @Test
    fun `missing or blank destination ids do not fabricate a route`() {
        assertThat(notificationLink(NotificationType.NEWS, " ", "event")).isNull()
        assertThat(notificationLink(NotificationType.SESSION_REMINDER, null, "")).isNull()
    }
}
