package ru.gohasoft.wanderingtable.data.game.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.data.game.local.LocalDataSource
import ru.gohasoft.wanderingtable.data.game.repository.catalog.OfflineFirstGameRepository
import ru.gohasoft.wanderingtable.data.game.repository.event.OfflineFirstGameEventRepository
import ru.gohasoft.wanderingtable.data.game.repository.table.OnlineClubTableRepository
import ru.gohasoft.wanderingtable.domain.game.repository.catalog.GameRepository
import ru.gohasoft.wanderingtable.domain.game.repository.event.GameEventRepository
import ru.gohasoft.wanderingtable.domain.game.repository.table.ClubTableRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface GameDataModule {
    @Binds
    fun bindTableRepository(impl: OnlineClubTableRepository): ClubTableRepository

    @Binds
    fun bindGameRepository(impl: OfflineFirstGameRepository): GameRepository

    @Binds
    fun bindGameEventRepository(impl: OfflineFirstGameEventRepository): GameEventRepository

    @Binds
    @IntoSet
    fun bindCacheCleaner(impl: LocalDataSource): CacheCleaner
}
