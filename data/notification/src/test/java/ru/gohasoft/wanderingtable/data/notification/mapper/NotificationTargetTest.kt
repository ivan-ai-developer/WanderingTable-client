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
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo

class NotificationTargetTest {
    @Test
    fun `legacy rows without destination remain readable`() {
        val stored = Json.decodeFromString<NotificationDbo>(
            """{"id":"old","title":"News","message":"Old news","createdAtEpochMillis":0,"isRead":false,"type":"NEWS"}"""
        )
        assertThat(stored.toNotification().target).isNull()
    }

    @ParameterizedTest
    @EnumSource(NotificationType::class)
    fun `every push kind retains its destination through storage`(type: NotificationType) {
        val target = if (type == NotificationType.NEWS) NotificationTarget.News("n1")
        else NotificationTarget.Event("e1")
        val notification = Notification("push", "Title", "Body", Instant.EPOCH, false, type, target)
        val stored = Json.encodeToString(notification.toDbo())
        assertThat(Json.decodeFromString<NotificationDbo>(stored).toNotification())
            .isEqualTo(notification)
    }

    @Test
    fun `news uses the note id and other pushes use the event id`() {
        assertThat(NotificationTarget.fromIds(NotificationType.NEWS, "note", "event"))
            .isEqualTo(NotificationTarget.News("note"))
        assertThat(NotificationTarget.fromIds(NotificationType.OPPONENT_FOUND, "note", "event"))
            .isEqualTo(NotificationTarget.Event("event"))
    }

    @Test
    fun `missing or blank destination ids do not fabricate a route`() {
        assertThat(NotificationTarget.fromIds(NotificationType.NEWS, " ", "event")).isNull()
        assertThat(NotificationTarget.fromIds(NotificationType.SESSION_REMINDER, null, "")).isNull()
    }
}
