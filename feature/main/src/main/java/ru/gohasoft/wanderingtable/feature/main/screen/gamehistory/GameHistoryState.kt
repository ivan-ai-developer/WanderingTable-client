package ru.gohasoft.wanderingtable.feature.main.screen.gamehistory

import androidx.compose.runtime.Stable
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.feature.main.model.GameHistoryItemUi

@Stable
internal data class GameHistoryState(
    val games: List<GameHistoryItemUi> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val nextPage: Int? = null,
    val isLoadingMore: Boolean = false,
    val nextPageError: TextResource? = null,
    val error: TextResource? = null,
)
