package ru.gohasoft.wanderingtable.data.user.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.user.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.user.repository.OfflineFirstUserRepository
import ru.gohasoft.wanderingtable.domain.user.repository.UserRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface UserDataModule {
    @Binds
    fun bindUserRepository(impl: OfflineFirstUserRepository): UserRepository

    @Binds
    @IntoSet
    fun bindCacheCleaner(impl: LocalDataSource): CacheCleaner
}
