package ru.gohasoft.wanderingtable.data.notification.di

import androidx.room.Room
import ru.gohasoft.wanderingtable.data.notification.local.NotificationDatabase
import ru.gohasoft.wanderingtable.data.notification.local.NotificationDao
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.network.di.AuthenticatedClient
import ru.gohasoft.wanderingtable.data.notification.remote.api.DevicesApi

@Module
@InstallIn(SingletonComponent::class)
internal object NotificationStorageModule {
    @Provides
    @Singleton
    fun provideDevicesApi(@AuthenticatedClient retrofit: Retrofit): DevicesApi =
        retrofit.create(DevicesApi::class.java)

    @Provides
    @Singleton
    @NotificationPreferences
    fun provideNotificationDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            // Keep the existing file so updates retain the feed and preferences.
            context.preferencesDataStoreFile("notification_settings")
        }

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): NotificationDatabase =
        Room.databaseBuilder(context, NotificationDatabase::class.java, "notification.db").build()

    @Provides
    fun notifications(database: NotificationDatabase): NotificationDao = database.notifications()
}
