package ru.gohasoft.wanderingtable.data.user.di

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
import ru.gohasoft.wanderingtable.data.user.local.db.UserDatabase
import ru.gohasoft.wanderingtable.data.user.local.db.dao.ProfileDao
import ru.gohasoft.wanderingtable.data.user.remote.api.UsersApi

@Module
@InstallIn(SingletonComponent::class)
internal object UserStorageModule {
    @Provides
    @Singleton
    fun provideUsersApi(@AuthenticatedClient retrofit: Retrofit): UsersApi =
        retrofit.create(UsersApi::class.java)

    @Provides
    @Singleton
    fun provideUserDatabase(@ApplicationContext context: Context): UserDatabase =
        Room.databaseBuilder(context, UserDatabase::class.java, UserDatabase.NAME)
            .build()

    @Provides
    fun provideProfileDao(database: UserDatabase): ProfileDao = database.profileDao()
}
