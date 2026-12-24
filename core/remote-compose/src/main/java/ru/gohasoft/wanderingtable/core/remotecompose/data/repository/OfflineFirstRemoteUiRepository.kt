package ru.gohasoft.wanderingtable.core.remotecompose.data.repository

import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import ru.gohasoft.wanderingtable.core.data.cache.AccountIdSource
import ru.gohasoft.wanderingtable.core.data.repository.ResultFlow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.exception.asAppException
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.core.remotecompose.data.local.RemoteUiLocalDataSource
import ru.gohasoft.wanderingtable.core.remotecompose.data.remote.RemoteUiRemoteDataSource

internal class OfflineFirstRemoteUiRepository @Inject constructor(
    private val accounts: AccountIdSource,
    private val local: RemoteUiLocalDataSource,
    private val remote: RemoteUiRemoteDataSource,
) : RemoteUiRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun <T : Any> getDocument(variant: RemoteUiVariant, decode: (ByteArray) -> T?): Flow<Result<T>> =
        accounts.accountIds().distinctUntilChanged().flatMapLatest { account ->
            if (account == null) flowOf(Result.Error(NetworkException.Unauthorized()))
            else load(account, variant, decode)
        }.buffer(0).catch { emit(Result.Error(it.asAppException())) }

    // One snapshot per subscription keeps the validator paired with exactly the bytes it
    // describes. Pass the decoded instance through 304 without resetting player state.
    private fun <T : Any> load(
        account: String,
        variant: RemoteUiVariant,
        decode: (ByteArray) -> T?,
    ): Flow<Result<T>> = flow {
        val row = local.read(account, variant)
        val cached = row?.bytes?.let(decode)
        if (row != null && cached == null) local.remove(account, variant)
        val validator = if (cached == null) null else row.etag
        val refresh = ResultFlow.onlineOnly {
            val payload = remote.fetch(variant, validator) ?: return@onlineOnly cached
            val document = decode(payload.bytes) ?: throw NetworkException.Serialization()
            local.save(account, variant, payload.etag, payload.bytes)
            document
        }
        emitAll(refresh.map { result ->
            when (result) {
                is Result.Loading -> Result.Loading(cached)
                is Result.Success -> result
                is Result.Error -> when (result.error) {
                    is NetworkException.Unauthorized,
                    is NetworkException.Forbidden,
                    is NetworkException.NotFound -> {
                        local.remove(account, variant)
                        Result.Error(result.error)
                    }
                    else -> Result.Error(result.error, cached)
                }
            }
        })
    }.flowOn(Dispatchers.IO)
}
