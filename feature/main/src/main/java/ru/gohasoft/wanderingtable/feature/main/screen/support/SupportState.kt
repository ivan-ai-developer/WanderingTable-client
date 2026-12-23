package ru.gohasoft.wanderingtable.feature.main.screen.support

import androidx.compose.remote.core.CoreDocument
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

internal sealed interface SupportState {
    data object Loading : SupportState
    data class Ready(val document: CoreDocument) : SupportState
    data class Error(val message: TextResource) : SupportState
}
