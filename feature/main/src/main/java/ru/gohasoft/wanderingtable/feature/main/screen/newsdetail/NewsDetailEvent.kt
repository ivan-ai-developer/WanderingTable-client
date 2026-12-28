package ru.gohasoft.wanderingtable.feature.main.screen.newsdetail

import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant

internal sealed interface NewsDetailEvent {
    data class OnNavigate(val deepLink: DeepLink) : NewsDetailEvent
    data class OnVariant(val variant: RemoteUiVariant) : NewsDetailEvent
    data object OnResume : NewsDetailEvent
    data object OnBackClick : NewsDetailEvent
    data object OnEditClick : NewsDetailEvent
    data object OnRetryClick : NewsDetailEvent
}
