package ru.gohasoft.wanderingtable.data.remoteui.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.domain.remoteui.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.data.remoteui.local.RemoteUiLocalDataSource
import ru.gohasoft.wanderingtable.data.remoteui.repository.OfflineFirstRemoteUiRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface RemoteUiDataModule {
    @Binds
    fun bindRemoteUiRepository(impl: OfflineFirstRemoteUiRepository): RemoteUiRepository

    @Binds
    @IntoSet
    fun bindRemoteUiCleaner(impl: RemoteUiLocalDataSource): CacheCleaner
}
