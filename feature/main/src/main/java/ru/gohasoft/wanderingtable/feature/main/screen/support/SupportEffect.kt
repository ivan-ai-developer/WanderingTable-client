package ru.gohasoft.wanderingtable.feature.main.screen.support

internal sealed interface SupportEffect {
    data class OpenDialer(val phoneNumber: String) : SupportEffect
}
