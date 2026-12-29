package ru.gohasoft.wanderingtable.data.notification.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.domain.notification.push.NotificationChannelProvider
import ru.gohasoft.wanderingtable.domain.notification.push.PushTokenProvider
import ru.gohasoft.wanderingtable.domain.notification.repository.DeviceRepository
import ru.gohasoft.wanderingtable.domain.notification.repository.NotificationRepository
import ru.gohasoft.wanderingtable.domain.notification.repository.NotificationSettingsRepository
import ru.gohasoft.wanderingtable.data.notification.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.notification.push.AndroidNotificationChannelProvider
import ru.gohasoft.wanderingtable.data.notification.push.FirebasePushTokenProvider
import ru.gohasoft.wanderingtable.data.notification.repository.RoomNotificationRepository
import ru.gohasoft.wanderingtable.data.notification.repository.DataStoreNotificationSettingsRepository
import ru.gohasoft.wanderingtable.data.notification.repository.NetworkDeviceRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface NotificationDataModule {
    @Binds
    fun bindNotificationChannelProvider(
        impl: AndroidNotificationChannelProvider,
    ): NotificationChannelProvider

    @Binds
    fun bindDeviceRepository(impl: NetworkDeviceRepository): DeviceRepository

    @Binds
    fun bindNotificationRepository(impl: RoomNotificationRepository): NotificationRepository

    @Binds
    fun bindNotificationSettingsRepository(
        impl: DataStoreNotificationSettingsRepository,
    ): NotificationSettingsRepository

    @Binds
    fun bindPushTokenProvider(impl: FirebasePushTokenProvider): PushTokenProvider

    @Binds
    @IntoSet
    fun bindCacheCleaner(impl: LocalDataSource): CacheCleaner
}
