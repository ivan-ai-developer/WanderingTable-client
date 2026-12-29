package ru.gohasoft.wanderingtable.data.game.di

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
import ru.gohasoft.wanderingtable.data.game.local.db.GameDatabase
import ru.gohasoft.wanderingtable.data.game.remote.catalog.api.GamesApi
import ru.gohasoft.wanderingtable.data.game.remote.event.api.EventsApi
import ru.gohasoft.wanderingtable.data.game.remote.table.api.ClubTablesApi

@Module
@InstallIn(SingletonComponent::class)
internal object GameStorageModule {
    @Provides
    @Singleton
    fun provideGamesApi(@AuthenticatedClient retrofit: Retrofit): GamesApi =
        retrofit.create(GamesApi::class.java)

    @Provides
    @Singleton
    fun provideTablesApi(@AuthenticatedClient retrofit: Retrofit): ClubTablesApi =
        retrofit.create(ClubTablesApi::class.java)

    @Provides
    @Singleton
    fun provideEventsApi(@AuthenticatedClient retrofit: Retrofit): EventsApi =
        retrofit.create(EventsApi::class.java)

    @Provides
    @Singleton
    fun provideGameDatabase(@ApplicationContext context: Context): GameDatabase =
        Room.databaseBuilder(context, GameDatabase::class.java, GameDatabase.NAME)
            .build()
}
