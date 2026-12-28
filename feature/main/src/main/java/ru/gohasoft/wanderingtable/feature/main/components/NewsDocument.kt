package ru.gohasoft.wanderingtable.feature.main.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource

internal sealed interface NewsDocumentState {
    data object Loading : NewsDocumentState
    data object Fallback : NewsDocumentState
    data class Ready(val source: RemoteDocumentSource) : NewsDocumentState
}

internal fun Result<RemoteDocumentSource>.toNewsDocumentState(): NewsDocumentState {
    // The repository also supplies a usable cached revision during refresh and on transient errors.
    data?.let { return NewsDocumentState.Ready(it) }
    return if (isLoading) NewsDocumentState.Loading else NewsDocumentState.Fallback
}

@Composable
internal fun newsVariant(id: String?): RemoteUiVariant? {
    if (id.isNullOrBlank() || id == RemoteUiVariant.SUPPORT) return null
    return RemoteUiVariant(id, LocalConfiguration.current.locales[0].toLanguageTag(), isSystemInDarkTheme())
}

// A completed decode with no document is a failure, distinct from a pending player.
private class PreparedPlayer(val document: RemoteDocument?)

@Composable
internal fun NewsDocumentContent(
    variant: RemoteUiVariant?,
    state: NewsDocumentState?,
    loading: @Composable () -> Unit,
    fallback: @Composable () -> Unit,
    remote: @Composable (RemoteDocument) -> Unit,
) {
    when {
        variant == null || state == NewsDocumentState.Fallback -> fallback()
        state is NewsDocumentState.Ready -> key(variant) {
            // Each row owns a separate player. Keep it visible during a same-variant refresh.
            val player = produceState<PreparedPlayer?>(null, state.source) {
                value = PreparedPlayer(state.source.newDocument())
            }.value
            when {
                player == null -> loading()
                player.document == null -> fallback()
                else -> remote(player.document)
            }
        }
        else -> loading()
    }
}
