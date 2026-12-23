package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

internal sealed interface HomeEvent {
    data object OnNextGameClick : HomeEvent
    data class OnNewsClick(val newsId: String) : HomeEvent
    data object OnSeeAllNewsClick : HomeEvent
    data class OnLoadNewsPage(val page: Int) : HomeEvent
    data object OnRefresh : HomeEvent
    data object OnRetryClick : HomeEvent
}
