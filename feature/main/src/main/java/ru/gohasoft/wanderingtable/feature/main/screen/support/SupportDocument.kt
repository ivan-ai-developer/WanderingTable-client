package ru.gohasoft.wanderingtable.feature.main.screen.support

import androidx.compose.remote.core.CoreDocument
import androidx.compose.remote.core.RemoteComposeBuffer
import androidx.compose.remote.player.compose.ExperimentalRemotePlayerApi
import androidx.compose.remote.player.compose.RemoteComposePlayerFlags
import androidx.compose.remote.player.compose.embedded.RcPlayer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private const val CALL_ACTION = 1

// AndroidX alpha26 requires opting into its embedded player before the first composition.
@Suppress("RestrictedApi")
@OptIn(ExperimentalRemotePlayerApi::class)
internal fun decodeSupportDocument(bytes: ByteArray): CoreDocument {
    val document = CoreDocument()
    document.initFromBuffer(RemoteComposeBuffer.fromInputStream(bytes.inputStream()))
    require(document.rootLayoutComponent != null)
    require(document.canBeDisplayed(CoreDocument.MAJOR_VERSION, CoreDocument.MINOR_VERSION, 0L))
    RemoteComposePlayerFlags.isEmbeddedPlayerEnabled = true
    return document
}

@Suppress("RestrictedApi")
@Composable
internal fun SupportDocument(
    document: CoreDocument,
    onCall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    RcPlayer(
        document = document,
        modifier = modifier,
        trustedContent = false,
        onAction = { id, metadata ->
            if (id == CALL_ACTION && metadata != null) onCall(metadata)
        },
    )
}
