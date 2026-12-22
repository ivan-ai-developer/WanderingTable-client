package ru.gohasoft.wanderingtable.feature.main.screen.createnews

internal sealed interface CreateNewsEvent {
    data object OnBackClick : CreateNewsEvent
    data object OnRetryClick : CreateNewsEvent
    data class OnImageSelected(val uri: String) : CreateNewsEvent
    data object OnRemoveImageClick : CreateNewsEvent
    data class OnTitleChanged(val title: String) : CreateNewsEvent
    data class OnContentChanged(val content: String) : CreateNewsEvent
    data object OnSubmitClick : CreateNewsEvent
}
