package ru.gohasoft.wanderingtable.data.notification.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.notification.di.NotificationPreferences
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationSettingsDbo

/** Stores the push feed and device preferences. Logout clears only the feed. */
internal class LocalDataSource @Inject constructor(
    @param:NotificationPreferences private val dataStore: DataStore<Preferences>,
    private val dao: NotificationDao,
) : CacheCleaner {
    fun getNotifications(): Flow<List<NotificationDbo>> = dao.observe()

    suspend fun addNotification(notification: NotificationDbo) = dao.insert(notification)

    suspend fun markAsRead(notificationId: String) = dao.markAsRead(notificationId)

    suspend fun clearNotifications() = dao.clear()

    override suspend fun clear() = clearNotifications()

    fun getSettings(): Flow<NotificationSettingsDbo> = dataStore.data.map { prefs ->
        NotificationSettingsDbo(
            pushEnabled = prefs[PUSH] ?: true,
            opponentsMatch = prefs[OPPONENTS] ?: true,
            clubNews = prefs[NEWS] ?: true,
            gameReminders = prefs[REMINDERS] ?: true,
            mutedGameIds = prefs[MUTED].orEmpty(),
            watchedGameIds = prefs[WATCHED].orEmpty(),
        )
    }

    suspend fun saveSettings(settings: NotificationSettingsDbo) {
        dataStore.edit { prefs ->
            prefs[PUSH] = settings.pushEnabled
            prefs[OPPONENTS] = settings.opponentsMatch
            prefs[NEWS] = settings.clubNews
            prefs[REMINDERS] = settings.gameReminders
            prefs[MUTED] = settings.mutedGameIds
            prefs[WATCHED] = settings.watchedGameIds
        }
    }

    private companion object {
        val PUSH = booleanPreferencesKey("push_enabled")
        val OPPONENTS = booleanPreferencesKey("opponents_match")
        val NEWS = booleanPreferencesKey("club_news")
        val REMINDERS = booleanPreferencesKey("game_reminders")
        val MUTED = stringSetPreferencesKey("muted_game_ids")
        val WATCHED = stringSetPreferencesKey("watched_game_ids")
    }
}
