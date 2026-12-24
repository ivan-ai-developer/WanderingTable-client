package ru.gohasoft.wanderingtable.core.remotecompose.data.local

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.gohasoft.wanderingtable.core.data.cache.AccountIdSource
import ru.gohasoft.wanderingtable.core.data.cache.CacheCleaner
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.db.dao.RemoteUiDao
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.dbo.RemoteUiDbo

@Singleton
internal class RemoteUiLocalDataSource @Inject constructor(
    private val dao: RemoteUiDao,
    private val accounts: AccountIdSource,
) : CacheCleaner {
    private val writes = Mutex()

    suspend fun read(account: String, variant: RemoteUiVariant) = withErrorHandling {
        dao.find(account, variant.id, variant.language, variant.dark)
    }

    suspend fun remove(account: String, variant: RemoteUiVariant) = withErrorHandling {
        dao.remove(account, variant.id, variant.language, variant.dark)
    }

    suspend fun save(account: String, variant: RemoteUiVariant, etag: String?, bytes: ByteArray) = withErrorHandling {
        // Serialize the account check + write with logout, never hold the lock over HTTP.
        writes.withLock {
            if (accounts.accountIds().first() != account) throw NetworkException.Unauthorized()
            dao.save(RemoteUiDbo(account, variant.id, variant.language, variant.dark, etag, bytes))
        }
    }

    override suspend fun clear() = writes.withLock { dao.clear() }
}
