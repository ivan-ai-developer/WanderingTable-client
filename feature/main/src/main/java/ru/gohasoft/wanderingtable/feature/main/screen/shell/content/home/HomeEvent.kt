package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant

internal sealed interface HomeEvent {
    data class OnCardShown(val variant: RemoteUiVariant) : HomeEvent
    data class OnCardHidden(val variant: RemoteUiVariant) : HomeEvent
    data object OnNextGameClick : HomeEvent
    data class OnNewsClick(val newsId: String) : HomeEvent
    data object OnSeeAllNewsClick : HomeEvent
    data class OnLoadNewsPage(val page: Int) : HomeEvent
    data object OnRefresh : HomeEvent
    data object OnRetryClick : HomeEvent
}
