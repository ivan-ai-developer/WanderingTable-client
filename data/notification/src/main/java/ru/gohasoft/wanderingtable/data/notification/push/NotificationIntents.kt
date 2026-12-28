package ru.gohasoft.wanderingtable.data.notification.push

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.UUID
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationOpenRequest
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkCodec
import ru.gohasoft.wanderingtable.core.deeplink.isLinkId

object NotificationIntents {
    private const val ACTION_OPEN = "ru.gohasoft.wanderingtable.OPEN_NOTIFICATION"
    private const val REQUEST_ID = "notification_request_id"
    private const val NOTIFICATION_ID = "notification_id"
    private const val NOTE_ID = "notification_note_id"
    private const val EVENT_ID = "notification_event_id"
    private const val DEEP_LINK = "notification_deep_link"

    internal fun pendingIntent(context: Context, notification: Notification): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        intent.action = ACTION_OPEN
        // A distinct data URI prevents another notification from replacing this intent's extras.
        intent.data = Uri.Builder().scheme("wanderingtable").authority("notification")
            .appendPath(notification.id).build()
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra(REQUEST_ID, UUID.randomUUID().toString())
        intent.putExtra(NOTIFICATION_ID, notification.id)
        notification.deepLink?.let { intent.putExtra(DEEP_LINK, DeepLinkCodec.encode(it)) }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun read(intent: Intent): NotificationOpenRequest? {
        if (intent.action != ACTION_OPEN) return null
        val requestId = intent.getStringExtra(REQUEST_ID)
            ?.takeIf(String::isNotBlank)
            ?: return null
        val notificationId = intent.getStringExtra(NOTIFICATION_ID)
            ?.takeIf(String::isNotBlank)
            ?: return null
        val link = if (intent.hasExtra(DEEP_LINK)) {
            DeepLinkCodec.decode(intent.getStringExtra(DEEP_LINK))
        } else {
            // PendingIntents issued before the upgrade still carry individual IDs.
            intent.getStringExtra(NOTE_ID)?.takeIf(::isLinkId)?.let(DeepLink::News)
                ?: intent.getStringExtra(EVENT_ID)?.takeIf(::isLinkId)?.let(DeepLink::Event)
        }
        return NotificationOpenRequest(requestId, notificationId, link)
    }
}
