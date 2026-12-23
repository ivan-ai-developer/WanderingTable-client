package ru.gohasoft.wanderingtable.data.main.di

import dagger.Binds
import ru.gohasoft.wanderingtable.core.domain.repository.ClubTableRepository
import ru.gohasoft.wanderingtable.data.main.repository.OnlineClubTableRepository
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.core.domain.repository.GameEventRepository
import ru.gohasoft.wanderingtable.core.domain.repository.GameRepository
import ru.gohasoft.wanderingtable.core.domain.repository.NewsRepository
import ru.gohasoft.wanderingtable.core.domain.repository.SupportRepository
import ru.gohasoft.wanderingtable.core.domain.repository.UserRepository
import ru.gohasoft.wanderingtable.data.main.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.main.repository.OfflineFirstGameEventRepository
import ru.gohasoft.wanderingtable.data.main.repository.OfflineFirstGameRepository
import ru.gohasoft.wanderingtable.data.main.repository.OfflineFirstNewsRepository
import ru.gohasoft.wanderingtable.data.main.repository.OfflineFirstUserRepository
import ru.gohasoft.wanderingtable.data.main.repository.OnlineSupportRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface MainDataModule {

    @Binds
    fun bindTableRepository(impl: OnlineClubTableRepository): ClubTableRepository

    @Binds
    fun bindGameRepository(impl: OfflineFirstGameRepository): GameRepository

    @Binds
    fun bindGameEventRepository(impl: OfflineFirstGameEventRepository): GameEventRepository

    @Binds
    fun bindNewsRepository(impl: OfflineFirstNewsRepository): NewsRepository

    @Binds
    fun bindSupportRepository(impl: OnlineSupportRepository): SupportRepository

    @Binds
    fun bindUserRepository(impl: OfflineFirstUserRepository): UserRepository

    /** Registers this module's Room store for the wipe that logging out performs. */
    @Binds
    @IntoSet
    fun bindCacheCleaner(impl: LocalDataSource): CacheCleaner
}
