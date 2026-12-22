package ru.gohasoft.wanderingtable.feature.main.screen.gamedetail

internal sealed interface GameDetailEvent {
    data object OnRefresh : GameDetailEvent
    data object OnResume : GameDetailEvent
    data object OnBackClick : GameDetailEvent
    data object OnPrimaryActionClick : GameDetailEvent
    data object OnStartClick : GameDetailEvent
    data object OnFinishClick : GameDetailEvent
    data object OnDismissResults : GameDetailEvent
    data class OnResultChanged(val id: String, val value: String) : GameDetailEvent
    data object OnSubmitResults : GameDetailEvent
    data object OnRetryClick : GameDetailEvent
}
