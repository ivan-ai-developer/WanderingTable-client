package ru.gohasoft.wanderingtable.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant

interface RemoteUiRepository {
    /**
     * Decode on a worker thread before replacing the last usable revision. Returning null
     * rejects the payload. The platform-specific player instance stays with this collector.
     */
    fun <T : Any> getDocument(variant: RemoteUiVariant, decode: (ByteArray) -> T?): Flow<Result<T>>
}
