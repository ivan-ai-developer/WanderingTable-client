package ru.gohasoft.wanderingtable.feature.main.screen.about

internal sealed interface AboutAppEvent {
    data object OnBackClick : AboutAppEvent
}
