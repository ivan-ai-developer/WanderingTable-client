package ru.gohasoft.wanderingtable.core.remotecompose

import androidx.compose.remote.core.CoreDocument
import androidx.compose.remote.core.RemoteComposeBuffer
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant

/** Per-player state. Never share a mutable AndroidX document across hosts or cache it on disk. */
@Suppress("RestrictedApi")
class RemoteDocument private constructor(internal val core: CoreDocument) {
    companion object {
        fun decode(bytes: ByteArray): RemoteDocument? {
            if (bytes.size !in 1..RemoteUiVariant.MAX_BYTES) return null
            return try {
                val document = CoreDocument()
                document.initFromBuffer(RemoteComposeBuffer.fromInputStream(bytes.inputStream()))
                if (document.rootLayoutComponent == null ||
                    !document.canBeDisplayed(CoreDocument.MAJOR_VERSION, CoreDocument.MINOR_VERSION, 0L)
                ) return null
                RemoteDocument(document)
            } catch (_: RuntimeException) {
                null
            }
        }
    }
}
