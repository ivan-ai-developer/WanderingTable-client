package ru.gohasoft.wanderingtable.feature.main.screen.support

internal sealed interface SupportEvent {
    data class OnLoad(val language: String, val dark: Boolean) : SupportEvent
    data object OnRetryClick : SupportEvent
    data object OnBackClick : SupportEvent
    data class OnCallClick(val number: String) : SupportEvent
    data class OnDialerUnavailable(val number: String) : SupportEvent
}
