package ru.gohasoft.wanderingtable.core.remotecompose

import androidx.compose.remote.player.compose.ExperimentalRemotePlayerApi
import androidx.compose.remote.player.compose.RemoteComposePlayerFlags
import androidx.compose.remote.player.compose.embedded.RcPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier

/** The host must explicitly opt into each action. No Android context or intent crosses this API. */
@Suppress("RestrictedApi")
@OptIn(ExperimentalRemotePlayerApi::class)
@Composable
fun RemoteUiPlayer(
    document: RemoteDocument,
    modifier: Modifier = Modifier,
    onDial: ((String) -> Unit)? = null,
) {
    val handler = rememberUpdatedState(onDial)
    key(document) {
        RemoteComposePlayerFlags.isEmbeddedPlayerEnabled = true
        RcPlayer(
            document = document.core,
            modifier = modifier,
            trustedContent = false,
            onAction = { id, metadata -> dispatchRemoteAction(id, metadata, handler.value) },
        )
    }
}

private const val DIAL = 1
private val internationalNumber = Regex("""\+[1-9][0-9]{6,14}""")

fun isRemoteDialNumber(number: String): Boolean = internationalNumber.matches(number)

internal fun dispatchRemoteAction(id: Int, metadata: String?, onDial: ((String) -> Unit)?) {
    if (id == DIAL && metadata != null && isRemoteDialNumber(metadata)) onDial?.invoke(metadata)
}
