package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import androidx.compose.runtime.Stable
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource
import ru.gohasoft.wanderingtable.feature.main.model.GameEventUi
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi

@Stable
internal data class HomeState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    /** The soonest planned play the user is in, or null when they have none coming up. */
    val nextGame: GameEventUi? = null,
    val news: List<NewsItemUi> = emptyList(),
    val cards: Map<RemoteUiVariant, RemoteDocumentSource> = emptyMap(),
    val showAllNews: Boolean = false,
    val nextNewsPage: Int? = null,
    val isLoadingMore: Boolean = false,
    val nextPageError: TextResource? = null,
    val error: TextResource? = null,
) {

    /** The design shows three posts on Home; "See all" opens the rest in place. */
    val visibleNews: List<NewsItemUi>
        get() = if (showAllNews) news else news.take(PREVIEW_NEWS_COUNT)

    val canShowAllNews: Boolean
        get() = !showAllNews && (news.size > PREVIEW_NEWS_COUNT || nextNewsPage != null)

    private companion object {
        const val PREVIEW_NEWS_COUNT = 3
    }
}
