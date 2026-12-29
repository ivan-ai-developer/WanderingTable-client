package ru.gohasoft.wanderingtable.data.remoteui.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit
import ru.gohasoft.wanderingtable.core.network.di.AuthenticatedClient
import ru.gohasoft.wanderingtable.data.remoteui.local.db.RemoteUiDatabase
import ru.gohasoft.wanderingtable.data.remoteui.local.db.dao.RemoteUiDao
import ru.gohasoft.wanderingtable.data.remoteui.remote.api.RemoteUiApi

@Module
@InstallIn(SingletonComponent::class)
internal object RemoteUiStorageModule {
    @Provides
    @Singleton
    fun provideRemoteUiApi(@AuthenticatedClient retrofit: Retrofit): RemoteUiApi =
        retrofit.create(RemoteUiApi::class.java)

    @Provides
    @Singleton
    fun provideRemoteUiDatabase(@ApplicationContext context: Context): RemoteUiDatabase =
        Room.databaseBuilder(context, RemoteUiDatabase::class.java, RemoteUiDatabase.NAME)
            .build()

    @Provides
    fun provideRemoteUiDao(database: RemoteUiDatabase): RemoteUiDao = database.remoteUiDao()
}
