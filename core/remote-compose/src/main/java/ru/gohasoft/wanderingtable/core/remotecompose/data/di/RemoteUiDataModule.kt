package ru.gohasoft.wanderingtable.core.remotecompose.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.RemoteUiLocalDataSource
import ru.gohasoft.wanderingtable.core.remotecompose.data.repository.OfflineFirstRemoteUiRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface RemoteUiDataModule {
    @Binds
    fun bindRemoteUiRepository(impl: OfflineFirstRemoteUiRepository): RemoteUiRepository

    @Binds
    @IntoSet
    fun bindRemoteUiCleaner(impl: RemoteUiLocalDataSource): CacheCleaner
}
