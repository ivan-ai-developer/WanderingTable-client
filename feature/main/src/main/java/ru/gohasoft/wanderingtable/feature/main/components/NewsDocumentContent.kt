package ru.gohasoft.wanderingtable.feature.main.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument
import ru.gohasoft.wanderingtable.domain.remoteui.model.RemoteUiVariant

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
