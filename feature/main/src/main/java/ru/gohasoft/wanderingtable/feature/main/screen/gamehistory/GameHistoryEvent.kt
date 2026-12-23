package ru.gohasoft.wanderingtable.feature.main.screen.gamehistory

internal sealed interface GameHistoryEvent {
    data object OnBackClick : GameHistoryEvent
    data object OnRetryClick : GameHistoryEvent
    data object OnRefresh : GameHistoryEvent
    data class OnLoadPage(val page: Int) : GameHistoryEvent
    data class OnGameClick(val eventId: String) : GameHistoryEvent
}
