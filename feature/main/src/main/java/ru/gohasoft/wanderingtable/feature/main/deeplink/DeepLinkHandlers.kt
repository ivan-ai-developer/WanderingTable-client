package ru.gohasoft.wanderingtable.feature.main.deeplink

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkHandler

@Module
@InstallIn(ActivityRetainedComponent::class)
internal interface DeepLinkHandlers {
    @Binds @IntoMap @ClassKey(DeepLink.News::class)
    fun news(handler: NewsDeepLinkHandler): DeepLinkHandler<*>

    @Binds @IntoMap @ClassKey(DeepLink.Event::class)
    fun event(handler: EventDeepLinkHandler): DeepLinkHandler<*>
}
