package ru.gohasoft.wanderingtable.domain.notification.repository

import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.domain.notification.model.NotificationSettings

interface NotificationSettingsRepository {

    fun getSettings(): Flow<Result<NotificationSettings>>

    fun updateSettings(settings: NotificationSettings): Flow<Result<NotificationSettings>>
}
