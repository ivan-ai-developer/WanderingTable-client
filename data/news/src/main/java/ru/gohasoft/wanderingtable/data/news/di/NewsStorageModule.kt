package ru.gohasoft.wanderingtable.data.news.di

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
import ru.gohasoft.wanderingtable.data.news.local.db.NewsDatabase
import ru.gohasoft.wanderingtable.data.news.local.db.dao.NewsDao
import ru.gohasoft.wanderingtable.data.news.remote.api.NotesApi

@Module
@InstallIn(SingletonComponent::class)
internal object NewsStorageModule {
    @Provides
    @Singleton
    fun provideNotesApi(@AuthenticatedClient retrofit: Retrofit): NotesApi =
        retrofit.create(NotesApi::class.java)

    @Provides
    @Singleton
    fun provideNewsDatabase(@ApplicationContext context: Context): NewsDatabase =
        Room.databaseBuilder(context, NewsDatabase::class.java, NewsDatabase.NAME)
            .build()

    @Provides
    fun provideNewsDao(database: NewsDatabase): NewsDao = database.newsDao()
}
