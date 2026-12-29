package ru.gohasoft.wanderingtable.data.news.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.news.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.news.repository.OfflineFirstNewsRepository
import ru.gohasoft.wanderingtable.domain.news.repository.NewsRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface NewsDataModule {
    @Binds
    fun bindNewsRepository(impl: OfflineFirstNewsRepository): NewsRepository

    @Binds
    @IntoSet
    fun bindCacheCleaner(impl: LocalDataSource): CacheCleaner
}
