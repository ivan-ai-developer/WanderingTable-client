package ru.gohasoft.wanderingtable.feature.main.components

import ru.gohasoft.wanderingtable.core.domain.Result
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
