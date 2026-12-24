package ru.gohasoft.wanderingtable.feature.main.screen.support

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument

internal sealed interface SupportState {
    data object Loading : SupportState
    data class Ready(val document: RemoteDocument, val refreshFailed: Boolean = false) : SupportState
    data class Error(val message: TextResource) : SupportState
}
