package ru.gohasoft.wanderingtable.core.remotecompose

import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Share a validated revision across rows, never the mutable CoreDocument of a running player. */
class RemoteDocumentSource private constructor(
    private val bytes: ByteArray,
    validated: RemoteDocument,
) {
    private val first = AtomicReference<RemoteDocument?>(validated)

    suspend fun newDocument(): RemoteDocument? =
        first.getAndSet(null) ?: withContext(Dispatchers.Default) { RemoteDocument.decode(bytes) }

    companion object {
        fun decode(bytes: ByteArray): RemoteDocumentSource? =
            RemoteDocument.decode(bytes)?.let { RemoteDocumentSource(bytes, it) }
    }
}
