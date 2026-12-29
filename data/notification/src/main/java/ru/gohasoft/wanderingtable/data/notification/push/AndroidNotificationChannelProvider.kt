package ru.gohasoft.wanderingtable.data.notification.push

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import ru.gohasoft.wanderingtable.domain.notification.model.NotificationType
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelProvider
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelSettings
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelStatus

internal class AndroidNotificationChannelProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NotificationChannelProvider {

    override fun getSettings(watchedGames: Map<String, String>): NotificationChannelSettings {
        PushChannels.createDefault(context)
        val manager = NotificationManagerCompat.from(context)
        val games = watchedGames.mapValues { (id, name) ->
            status(manager, PushChannels.createGame(context, id, name))
        }
        return NotificationChannelSettings(
            notificationsEnabled = manager.areNotificationsEnabled(),
            clubNews = status(manager, PushChannels.forType(NotificationType.NEWS)),
            gameReminders = status(manager, PushChannels.forType(NotificationType.SESSION_REMINDER)),
            opponents = status(manager, PushChannels.forType(NotificationType.OPPONENT_FOUND)),
            games = games,
        )
    }

    private fun status(manager: NotificationManagerCompat, channelId: String): NotificationChannelStatus {
        val channel = requireNotNull(manager.getNotificationChannel(channelId))
        val groupBlocked = channel.group?.let(manager::getNotificationChannelGroup)?.isBlocked == true
        return NotificationChannelStatus(
            id = channelId,
            name = channel.name.toString(),
            enabled = channel.importance != NotificationManager.IMPORTANCE_NONE && !groupBlocked,
        )
    }
}
