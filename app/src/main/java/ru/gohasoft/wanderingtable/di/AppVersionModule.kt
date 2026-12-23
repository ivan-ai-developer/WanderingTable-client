package ru.gohasoft.wanderingtable.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.gohasoft.wanderingtable.BuildConfig
import ru.gohasoft.wanderingtable.feature.main.AppVersionName

@Module
@InstallIn(SingletonComponent::class)
object AppVersionModule {
    @Provides
    @AppVersionName
    fun provideVersionName(): String = BuildConfig.VERSION_NAME
}
