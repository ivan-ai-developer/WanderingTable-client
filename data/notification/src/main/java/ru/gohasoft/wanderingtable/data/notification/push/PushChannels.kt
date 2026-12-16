package ru.gohasoft.wanderingtable.data.notification.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import ru.gohasoft.wanderingtable.data.notification.R
import ru.gohasoft.wanderingtable.core.domain.model.notification.NotificationType

object PushChannels {
    private const val CLUB = "wandering_table_club"
    private const val REMINDERS = "wandering_table_reminders"
    private const val OPPONENTS = "wandering_table_opponents"

    fun createDefault(context: Context) {
        NotificationManagerCompat.from(context).createNotificationChannels(
            listOf(
                channel(CLUB, context.getString(R.string.push_channel_name)).apply {
                    description = context.getString(R.string.push_channel_description)
                },
                channel(REMINDERS, context.getString(R.string.push_channel_reminders)),
                channel(OPPONENTS, context.getString(R.string.push_channel_opponents)),
            ),
        )
    }

    fun forType(type: NotificationType): String = when (type) {
        NotificationType.SESSION_REMINDER -> REMINDERS
        NotificationType.OPPONENT_FOUND, NotificationType.SESSION_INVITE -> OPPONENTS
        NotificationType.NEWS, NotificationType.GENERAL -> CLUB
    }

    fun createGame(context: Context, gameId: String, gameName: String?): String {
        val id = "wandering_table_game_$gameId"
        val name = gameName?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.push_channel_game, gameId)
        NotificationManagerCompat.from(context)
            .createNotificationChannel(channel(id, name))
        return id
    }

    private fun channel(id: String, name: String) =
        NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
}
