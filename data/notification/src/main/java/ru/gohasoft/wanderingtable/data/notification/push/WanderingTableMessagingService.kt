package ru.gohasoft.wanderingtable.data.notification.push

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.gohasoft.wanderingtable.data.notification.R
import ru.gohasoft.wanderingtable.core.domain.firstSuccessOrErrorData
import ru.gohasoft.wanderingtable.core.domain.model.notification.Notification
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationSettings
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationTarget
import ru.gohasoft.wanderingtable.core.domain.repository.DeviceRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NotificationRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NotificationSettingsRepository

/**
 * Receives pushes and turns them into two things: an entry in the in-app feed, and — when the
 * user's preferences allow it — a system notification.
 *
 * The feed is written regardless of those preferences: switching a topic off means "stop
 * interrupting me", not "hide it from the app".
 */
@AndroidEntryPoint
internal class WanderingTableMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var deviceRepository: DeviceRepository

    @Inject
    lateinit var notificationRepository: NotificationRepository

    @Inject
    lateinit var settingsRepository: NotificationSettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Fired on install, on token rotation, and after a data wipe. Re-registering is idempotent
     * server-side, so it is safe to send every time.
     */
    override fun onNewToken(token: String) {
        scope.launch { deviceRepository.registerPushToken(token).firstSuccessOrErrorData() }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.toNotification()
        // FCM runs this callback on a worker thread and may stop the service after it returns.
        runBlocking {
            notificationRepository.add(notification).firstSuccessOrErrorData()
            val settings = settingsRepository.getSettings().firstSuccessOrErrorData()
                ?: NotificationSettings()
            val watchedGameId = message.data[KEY_GAME_ID]?.takeIf { gameId ->
                notification.type == NotificationType.GENERAL &&
                message.data[KEY_EVENT_TYPE] == REGULAR_GAME &&
                gameId.isNotBlank()
            }
            if (settings.allows(watchedGameId)) {
                val channelId = if (watchedGameId != null) {
                    PushChannels.createGame(
                        this@WanderingTableMessagingService,
                        watchedGameId,
                        message.data[KEY_GAME_NAME],
                    )
                } else {
                    PushChannels.forType(notification.type)
                }
                showSystemNotification(notification, channelId)
            }
        }
    }

    /**
     * Reads the data payload first: a notification payload is only delivered to the app while it
     * is in the foreground, so the server is expected to send data messages.
     */
    private fun RemoteMessage.toNotification(): Notification {
        val type = data[KEY_TYPE]
            ?.let { name -> NotificationType.entries.firstOrNull { it.name == name } }
            ?: NotificationType.GENERAL
        return Notification(
            id = messageId ?: UUID.randomUUID().toString(),
            title = data.localized(KEY_TITLE) ?: notification?.title.orEmpty(),
            message = data.localized(KEY_BODY) ?: notification?.body.orEmpty(),
            createdAt = Instant.now(),
            isRead = false,
            type = type,
            target = NotificationTarget.fromIds(type, data["noteId"], data["eventId"]),
        )
    }

    private fun Map<String, String>.localized(key: String): String? {
        val language = Locale.getDefault().language
        return get("${key}_$language") ?: get("${key}_en") ?: get(key)
    }

    private fun NotificationSettings.allows(watchedGameId: String?): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !pushEnabled) return false
        return watchedGameId == null || watchedGameId in watchedGameIds
    }

    private fun showSystemNotification(notification: Notification, channelId: String) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        // Below API 33 the permission does not exist and the check above always passes.
        val manager = NotificationManagerCompat.from(this)
        if (!granted || !manager.areNotificationsEnabled()) return

        val system = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setContentIntent(NotificationIntents.pendingIntent(this, notification))
            .setAutoCancel(true)
            .build()
        manager.notify(notification.id.hashCode(), system)
    }

    private companion object {
        const val KEY_EVENT_TYPE = "eventType"
        const val KEY_GAME_ID = "gameId"
        const val KEY_GAME_NAME = "gameName"
        const val REGULAR_GAME = "REGULAR_GAME"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_TYPE = "type"
    }
}
